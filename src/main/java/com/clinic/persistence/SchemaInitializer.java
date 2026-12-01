package com.clinic.persistence;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads {@code /db/schema.sql} from the classpath and executes DDL statements idempotently.
 */
public final class SchemaInitializer {

    private static final String SCHEMA_RESOURCE = "/db/schema.sql";

    private SchemaInitializer() {
    }

    public static void initialize(Connection connection) throws SQLException {
        String sql = loadSchemaSql();
        List<String> statements = splitStatements(sql);
        try (Statement stmt = connection.createStatement()) {
            for (String statement : statements) {
                stmt.execute(statement);
            }
        }
    }

    static String loadSchemaSql() {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Schema resource not found on classpath: " + SCHEMA_RESOURCE);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.stripLeading().startsWith("--")) {
                        sb.append(line).append('\n');
                    }
                }
                return sb.toString();
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read schema SQL resource.", ex);
        }
    }

    static List<String> splitStatements(String sql) {
        List<String> result = new ArrayList<>();
        for (String part : sql.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}

