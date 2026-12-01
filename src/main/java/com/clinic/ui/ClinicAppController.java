package com.clinic.ui;

import com.clinic.persistence.ClinicRepository;
import com.clinic.persistence.DatabaseConfig;
import com.clinic.persistence.DatabaseConnectionManager;
import com.clinic.persistence.InMemoryClinicRepository;
import com.clinic.persistence.PostgresClinicRepository;
import com.clinic.persistence.SampleDataSeeder;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;

import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates the active {@link ClinicRepository}, binds the Singleton managers,
 * and notifies UI panels when data or database connectivity changes.
 */
public class ClinicAppController {

    private final List<Runnable> changeListeners = new ArrayList<>();
    private volatile DatabaseConfig currentConfig;
    private volatile ClinicRepository activeRepository;
    private volatile boolean postgresConnected;

    public ClinicAppController() {
        this.currentConfig = DatabaseConfig.load(DatabaseConfig.DEFAULT_CONFIG_PATH);
        InMemoryClinicRepository memoryRepo = new InMemoryClinicRepository();
        SampleDataSeeder.seedIfEmpty(memoryRepo);
        bindRepository(memoryRepo, false);
    }

    /**
     * Checks whether {@code config/db.properties} exists, tests/initializes PostgreSQL off-EDT,
     * and returns a prepared {@link PostgresClinicRepository}, or {@code null} if no config file exists.
     */
    public PostgresClinicRepository prepareAutoConnectIfConfigured() throws SQLException, IOException {
        if (!Files.exists(DatabaseConfig.DEFAULT_CONFIG_PATH)) {
            return null;
        }
        return preparePostgresRepository(currentConfig, true, true, false);
    }

    /**
     * Connects to PostgreSQL, initializes schema and sample data if requested, and optionally saves config.
     * Safe to run on a background thread; call {@link #activatePostgres(DatabaseConfig, PostgresClinicRepository)}
     * on the EDT afterward to bind Singletons and refresh UI.
     */
    public PostgresClinicRepository preparePostgresRepository(
            DatabaseConfig config,
            boolean autoCreateSchema,
            boolean seedIfEmpty,
            boolean saveConfigFile
    ) throws SQLException, IOException {
        DatabaseConnectionManager connManager = new DatabaseConnectionManager(config);
        if (autoCreateSchema) {
            connManager.ensureDatabaseAndSchema();
        } else {
            connManager.testConnection();
            connManager.verifySchemaExists();
        }

        PostgresClinicRepository pgRepo = new PostgresClinicRepository(connManager);
        if (seedIfEmpty) {
            SampleDataSeeder.seedIfEmpty(pgRepo);
        }
        if (saveConfigFile) {
            config.save(DatabaseConfig.DEFAULT_CONFIG_PATH);
        }
        return pgRepo;
    }

    /**
     * Binds the prepared PostgreSQL repository to Singletons and notifies listeners.
     */
    public void activatePostgres(DatabaseConfig config, PostgresClinicRepository pgRepo) {
        this.currentConfig = config;
        bindRepository(pgRepo, true);
        notifyListeners();
    }

    public void switchToInMemory() {
        InMemoryClinicRepository memoryRepo = new InMemoryClinicRepository();
        SampleDataSeeder.seedIfEmpty(memoryRepo);
        bindRepository(memoryRepo, false);
        notifyListeners();
    }

    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    public void notifyListeners() {
        for (Runnable listener : changeListeners) {
            listener.run();
        }
    }

    public ClinicRepository getActiveRepository() {
        return activeRepository;
    }

    public DatabaseConfig getCurrentConfig() {
        return currentConfig;
    }

    public boolean isPostgresConnected() {
        return postgresConnected;
    }

    private void bindRepository(ClinicRepository repository, boolean postgres) {
        this.activeRepository = repository;
        this.postgresConnected = postgres;
        PatientDatabaseManager.getInstance().setRepository(repository);
        AppointmentSchedulingSystem.getInstance().setRepository(repository);
    }
}
