package com.clinic.persistence;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.MedicalRecord;
import com.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistence abstraction supporting both PostgreSQL JDBC and In-Memory storage.
 */
public interface ClinicRepository {

    String getStorageLabel();

    // Patients
    List<Patient> findAllPatients();

    Optional<Patient> findPatientById(Long id);

    List<Patient> searchPatients(String query);

    Patient savePatient(Patient patient);

    Patient updatePatient(Patient patient);

    void deletePatient(Long id);

    // Doctors
    List<Doctor> findAllDoctors();

    Optional<Doctor> findDoctorById(Long id);

    List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization);

    Doctor saveDoctor(Doctor doctor);

    Doctor updateDoctor(Doctor doctor);

    void deleteDoctor(Long id);

    // Appointments
    List<Appointment> findAllAppointments();

    Optional<Appointment> findAppointmentById(Long id);

    List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date);

    Appointment bookAppointmentAtomically(Appointment appointment);

    void updateAppointmentStatus(Long appointmentId, AppointmentStatus status, String notes);

    Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot);

    // Medical Records
    List<MedicalRecord> findAllMedicalRecords();

    List<MedicalRecord> findMedicalRecordsByPatient(Long patientId);

    MedicalRecord saveMedicalRecord(MedicalRecord record);

    void deleteMedicalRecord(Long id);
}

