package com.clinic.ui;

import com.clinic.persistence.ClinicRepository;
import com.clinic.persistence.PostgresClinicRepository;
import com.clinic.persistence.SampleDataSeeder;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates the active {@link ClinicRepository}, binds the Singleton managers,
 * and notifies UI panels when data changes.
 */
public class ClinicAppController {

    private final List<Runnable> changeListeners = new ArrayList<>();
    private final ClinicRepository activeRepository;
    private final boolean postgresConnected;

    public ClinicAppController() {
        this(new PostgresClinicRepository(), true);
        SampleDataSeeder.seedIfEmpty(activeRepository);
    }

    public ClinicAppController(ClinicRepository repository, boolean postgresConnected) {
        this.activeRepository = repository;
        this.postgresConnected = postgresConnected;
        PatientDatabaseManager.getInstance().setRepository(repository);
        AppointmentSchedulingSystem.getInstance().setRepository(repository);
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

    public boolean isPostgresConnected() {
        return postgresConnected;
    }
}
