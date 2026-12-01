package com.clinic.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Configuration holder for PostgreSQL JDBC connections, backed by {@code config/db.properties}
 * with optional environment variable overrides.
 */
public final class DatabaseConfig {

    public static final Path DEFAULT_CONFIG_PATH = Path.of("config", "db.properties");

    private final String host;
    private final int port;
    private final String databaseName;
    private final String username;
    private final String password;

    public DatabaseConfig(String host, int port, String databaseName, String username, String password) {
        this.host = (host == null || host.isBlank()) ? "localhost" : host.trim();
        this.port = port <= 0 ? 5432 : port;
        this.databaseName = (databaseName == null || databaseName.isBlank()) ? "clinic_db" : databaseName.trim();
        this.username = (username == null || username.isBlank()) ? "postgres" : username.trim();
        this.password = password == null ? "" : password;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String toJdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + databaseName;
    }

    public String toMaintenanceJdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/postgres";
    }

    /**
     * Loads config from {@code path} (if present) and applies environment variable overrides.
     */
    public static DatabaseConfig load(Path path) {
        Properties props = new Properties();
        if (path != null && Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException ignored) {
                // Fall back to defaults / environment variables
            }
        }

        String host = firstNonBlank(System.getenv("CLINIC_DB_HOST"), props.getProperty("db.host"), "localhost");
        int port = parsePort(firstNonBlank(System.getenv("CLINIC_DB_PORT"), props.getProperty("db.port"), "5432"));
        String dbName = firstNonBlank(System.getenv("CLINIC_DB_NAME"), props.getProperty("db.name"), "clinic_db");
        String user = firstNonBlank(System.getenv("CLINIC_DB_USER"), props.getProperty("db.user"), "postgres");
        String pass = System.getenv("CLINIC_DB_PASSWORD");
        if (pass == null) {
            pass = props.getProperty("db.password", "");
        }
        return new DatabaseConfig(host, port, dbName, user, pass);
    }

    /**
     * Persists configuration to {@code path}, creating parent directories if needed.
     */
    public void save(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Properties props = new Properties();
        props.setProperty("db.host", host);
        props.setProperty("db.port", String.valueOf(port));
        props.setProperty("db.name", databaseName);
        props.setProperty("db.user", username);
        props.setProperty("db.password", password);
        try (OutputStream out = Files.newOutputStream(path)) {
            props.store(out, "Medical Clinic Management System - PostgreSQL Configuration");
        }
    }

    private static int parsePort(String raw) {
        try {
            int p = Integer.parseInt(raw.trim());
            return (p > 0 && p <= 65535) ? p : 5432;
        } catch (NumberFormatException ex) {
            return 5432;
        }
    }

    private static String firstNonBlank(String a, String b, String fallback) {
        if (a != null && !a.isBlank()) {
            return a.trim();
        }
        if (b != null && !b.isBlank()) {
            return b.trim();
        }
        return fallback;
    }
}

