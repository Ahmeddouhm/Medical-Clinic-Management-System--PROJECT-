package com.clinic.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Simple PostgreSQL connection helper using a single connection string variable.
 */
public final class DatabaseConnection {

    public static final String CONNECTION_STRING =
            "jdbc:postgresql://localhost:5432/clinic_db?user=postgres&password=280306";

    private DatabaseConnection() {
    }

    public static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(CONNECTION_STRING);
    }
}