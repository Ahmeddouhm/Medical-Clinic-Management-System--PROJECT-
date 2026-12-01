package com.clinic.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Creates and tests JDBC connections to PostgreSQL, including database and schema initialization.
 */
public final class DatabaseConnectionManager {

    private static final Pattern SAFE_DB_NAME = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_]{0,62}");
    private static final List<String> REQUIRED_TABLES = List.of(
            "patients", "doctors", "appointments", "medical_records"
    );

    private volatile DatabaseConfig config;

    public DatabaseConnectionManager(DatabaseConfig config) {
        this.config = config;
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    public void setConfig(DatabaseConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("DatabaseConfig cannot be null.");
        }
        this.config = config;
    }

    public Connection openConnection() throws SQLException {
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(config.toJdbcUrl(), config.getUsername(), config.getPassword());
    }

    /**
     * Verifies PostgreSQL connectivity using a lightweight query.
     */
    public void testConnection() throws SQLException {
        try (Connection conn = openConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT 1")) {
            if (!rs.next()) {
                throw new SQLException("PostgreSQL connection test returned no result.");
            }
        }
    }

    /**
     * Tests server authentication and reports database/schema readiness cleanly.
     */
    public TestResult testServerAndDatabase() throws SQLException {
        try (Connection conn = openConnection()) {
            List<String> missing = findMissingTables(conn);
            if (missing.isEmpty()) {
                return new TestResult(true, true, "Connected to " + config.toJdbcUrl() + " (schema ready).");
            }
            return new TestResult(true, false,
                    "Connected to '" + config.getDatabaseName() + "', missing tables " + missing
                            + " — click 'Connect & Save' to create them.");
        } catch (SQLException initialFailure) {
            if (!"3D000".equals(initialFailure.getSQLState())) {
                throw initialFailure;
            }
            DriverManager.setLoginTimeout(5);
            try (Connection adminConn = DriverManager.getConnection(
                    config.toMaintenanceJdbcUrl(), config.getUsername(), config.getPassword());
                 Statement stmt = adminConn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT 1")) {
                if (!rs.next()) {
                    throw new SQLException("PostgreSQL server check returned no result.");
                }
            }
            return new TestResult(false, false,
                    "PostgreSQL server reachable! Database '" + config.getDatabaseName()
                            + "' does not exist yet — click 'Connect & Save' to create it.");
        }
    }

    /**
     * Ensures the configured target database exists by connecting to the {@code postgres}
     * maintenance database if needed, then initializes tables.
     */
    public void ensureDatabaseAndSchema() throws SQLException {
        String dbName = config.getDatabaseName();
        if (!SAFE_DB_NAME.matcher(dbName).matches()) {
            throw new IllegalArgumentException("Invalid database name: " + dbName);
        }

        try {
            testConnection();
        } catch (SQLException initialFailure) {
            if (!"3D000".equals(initialFailure.getSQLState())) {
                throw initialFailure;
            }
            DriverManager.setLoginTimeout(5);
            try (Connection adminConn = DriverManager.getConnection(
                    config.toMaintenanceJdbcUrl(), config.getUsername(), config.getPassword());
                 PreparedStatement check = adminConn.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
                check.setString(1, dbName);
                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) {
                        try (Statement createStmt = adminConn.createStatement()) {
                            createStmt.execute("CREATE DATABASE \"" + dbName + "\"");
                        }
                    }
                }
            }
        }

        try (Connection conn = openConnection()) {
            SchemaInitializer.initialize(conn);
        }
    }

    /**
     * Verifies all required clinic tables exist in the connected database.
     */
    public void verifySchemaExists() throws SQLException {
        try (Connection conn = openConnection()) {
            List<String> missing = findMissingTables(conn);
            if (!missing.isEmpty()) {
                throw new IllegalStateException("Database '" + config.getDatabaseName()
                        + "' is missing required tables: " + String.join(", ", missing)
                        + ". Enable 'Auto-create database & tables' or run src/main/resources/db/schema.sql.");
            }
        }
    }

    private List<String> findMissingTables(Connection conn) throws SQLException {
        List<String> missing = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT to_regclass(?)")) {
            for (String table : REQUIRED_TABLES) {
                ps.setString(1, "public." + table);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getString(1) == null) {
                        missing.add(table);
                    }
                }
            }
        }
        return missing;
    }

    public record TestResult(boolean databaseExists, boolean schemaReady, String message) {
    }
}
