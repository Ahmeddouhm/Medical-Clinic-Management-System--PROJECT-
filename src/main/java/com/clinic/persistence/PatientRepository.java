package com.clinic.persistence;

import com.clinic.model.Patient;

import java.util.List;
import java.util.Optional;

/**
 * Interface Segregation Principle (ISP): focused contract for patient persistence only.
 */
public interface PatientRepository {

    List<Patient> findAllPatients();

    Optional<Patient> findPatientById(Long id);

    List<Patient> searchPatients(String query);

    Patient savePatient(Patient patient);

    Patient updatePatient(Patient patient);

    void deletePatient(Long id);
}

