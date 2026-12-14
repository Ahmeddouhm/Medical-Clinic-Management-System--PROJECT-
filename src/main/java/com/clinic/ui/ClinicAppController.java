package com.clinic.ui;

import com.clinic.observer.ClinicObserver;
import com.clinic.persistence.ClinicRepository;
import com.clinic.persistence.PostgresClinicRepository;
import com.clinic.persistence.SampleDataSeeder;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates the active {@link ClinicRepository}, binds the Singleton managers,
 * and acts as the Subject in the Observer Pattern to notify UI panels of changes.
 */
public class ClinicAppController {

    private final List<ClinicObserver> observers = new ArrayList<>();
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

    public void addObserver(ClinicObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(ClinicObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers() {
        for (ClinicObserver observer : new ArrayList<>(observers)) {
            observer.onClinicDataChanged();
        }
    }

    public ClinicRepository getActiveRepository() {
        return activeRepository;
    }

    public boolean isPostgresConnected() {
        return postgresConnected;
    }
}
