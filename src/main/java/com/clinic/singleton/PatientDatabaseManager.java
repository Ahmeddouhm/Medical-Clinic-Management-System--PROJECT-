package com.clinic.singleton;

import com.clinic.model.Patient;
import com.clinic.persistence.InMemoryClinicRepository;
import com.clinic.persistence.PatientRepository;

import java.util.List;
import java.util.Optional;

/**
 * Singleton Pattern + DIP + ISP: manages patient data consistently while depending only
 * on the segregated {@link PatientRepository} abstraction.
 */
public final class PatientDatabaseManager {

    private static PatientDatabaseManager instance;
    private PatientRepository repository;

    private PatientDatabaseManager() {
        this.repository = new InMemoryClinicRepository();
    }

    /** Returns the single shared {@link PatientDatabaseManager} instance. */
    public static synchronized PatientDatabaseManager getInstance() {
        if (instance == null) {
            instance = new PatientDatabaseManager();
        }
        return instance;
    }

    public synchronized void setRepository(PatientRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null.");
        }
        this.repository = repository;
    }

    public synchronized PatientRepository getRepository() {
        return repository;
    }

    public synchronized List<Patient> getAllPatients() {
        return repository.findAllPatients();
    }

    public synchronized Optional<Patient> getPatientById(Long id) {
        return repository.findPatientById(id);
    }

    public synchronized List<Patient> searchPatients(String query) {
        return repository.searchPatients(query);
    }

    public synchronized Patient registerPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        return repository.savePatient(patient);
    }

    public synchronized Patient updatePatient(Patient patient) {
        if (patient == null || patient.getId() == null) {
            throw new IllegalArgumentException("Patient and patient ID are required for update.");
        }
        return repository.updatePatient(patient);
    }

    public synchronized void deletePatient(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Patient ID is required for deletion.");
        }
        repository.deletePatient(id);
    }
}
