package com.clinic.singleton;

import com.clinic.model.Patient;
import com.clinic.persistence.ClinicRepository;
import com.clinic.persistence.InMemoryClinicRepository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Singleton Pattern: Central manager for all patient data operations,
 * ensuring consistent, thread-safe access and updates across the application.
 */
public final class PatientDatabaseManager {

    private static volatile PatientDatabaseManager instance;

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private volatile ClinicRepository repository;

    private PatientDatabaseManager() {
        this.repository = new InMemoryClinicRepository();
    }

    /**
     * Returns the single global {@link PatientDatabaseManager} instance using double-checked locking.
     */
    public static PatientDatabaseManager getInstance() {
        PatientDatabaseManager current = instance;
        if (current == null) {
            synchronized (PatientDatabaseManager.class) {
                current = instance;
                if (current == null) {
                    current = new PatientDatabaseManager();
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Binds the active persistence repository (e.g., PostgreSQL or In-Memory).
     */
    public void setRepository(ClinicRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null.");
        }
        lock.writeLock().lock();
        try {
            this.repository = repository;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public ClinicRepository getRepository() {
        return repository;
    }

    public List<Patient> getAllPatients() {
        lock.readLock().lock();
        try {
            return repository.findAllPatients();
        } finally {
            lock.readLock().unlock();
        }
    }

    public Optional<Patient> getPatientById(Long id) {
        lock.readLock().lock();
        try {
            return repository.findPatientById(id);
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<Patient> searchPatients(String query) {
        lock.readLock().lock();
        try {
            return repository.searchPatients(query);
        } finally {
            lock.readLock().unlock();
        }
    }

    public Patient registerPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        lock.writeLock().lock();
        try {
            return repository.savePatient(patient);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Patient updatePatient(Patient patient) {
        if (patient == null || patient.getId() == null) {
            throw new IllegalArgumentException("Patient and patient ID are required for update.");
        }
        lock.writeLock().lock();
        try {
            return repository.updatePatient(patient);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void deletePatient(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Patient ID is required for deletion.");
        }
        lock.writeLock().lock();
        try {
            repository.deletePatient(id);
        } finally {
            lock.writeLock().unlock();
        }
    }
}

