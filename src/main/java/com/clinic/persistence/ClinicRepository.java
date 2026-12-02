package com.clinic.persistence;

/**
 * Composite repository interface uniting the four segregated domain repositories
 * (Interface Segregation + Dependency Inversion).
 */
public interface ClinicRepository
        extends PatientRepository, DoctorRepository, AppointmentRepository, MedicalRecordRepository {

    String getStorageLabel();
}
