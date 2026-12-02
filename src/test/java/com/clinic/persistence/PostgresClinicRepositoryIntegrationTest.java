package com.clinic.persistence;

import com.clinic.factory.DoctorFactory;
import com.clinic.factory.MedicalRecordFactory;
import com.clinic.factory.MedicalRecordRequest;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.Patient;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test verifying {@link DatabaseConnection} and {@link PostgresClinicRepository}
 * against the configured PostgreSQL database.
 */
class PostgresClinicRepositoryIntegrationTest {

    @AfterEach
    void restoreInMemorySingletons() {
        InMemoryClinicRepository memory = new InMemoryClinicRepository();
        PatientDatabaseManager.getInstance().setRepository(memory);
        AppointmentSchedulingSystem.getInstance().setRepository(memory);
    }

    @Test
    void runsCrudAndSlotLockingAgainstPostgres() {
        try (Connection conn = DatabaseConnection.openConnection()) {
            assertFalse(conn.isClosed());
        } catch (Exception ex) {
            Assumptions.assumeTrue(false, "Skipping live Postgres test: " + ex.getMessage());
        }

        PostgresClinicRepository repo = new PostgresClinicRepository();
        PatientDatabaseManager patientMgr = PatientDatabaseManager.getInstance();
        AppointmentSchedulingSystem scheduler = AppointmentSchedulingSystem.getInstance();
        patientMgr.setRepository(repo);
        scheduler.setRepository(repo);

        Patient p = null;
        Doctor d = null;
        try {
            p = patientMgr.registerPatient(new Patient(
                    null, "Heba Adel", LocalDate.of(1993, 2, 12), "Female",
                    "01012340000", "heba@test.com", "Cairo", "A+", "None"
            ));
            assertNotNull(p.getId());

            String uniqueLicense = "PG-TEST-" + System.nanoTime();
            d = repo.saveDoctor(DoctorFactory.createDoctor(
                    DoctorSpecialization.NEUROLOGIST, null, "Dr. Karim Zaki", uniqueLicense, "01099990000"
            ));
            assertNotNull(d.getId());

            LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
            List<LocalTime> slots = scheduler.getAvailableSlots(d.getId(), nextMonday);
            assertFalse(slots.isEmpty());

            Long patientId = p.getId();
            Long doctorId = d.getId();
            Appointment booked = scheduler.bookAppointment(patientId, doctorId, nextMonday, slots.get(0), "Headache check");
            assertEquals(AppointmentStatus.SCHEDULED, booked.getStatus());

            assertThrows(IllegalStateException.class, () ->
                    scheduler.bookAppointment(patientId, doctorId, nextMonday, slots.get(0), "Double book"));

            scheduler.completeAppointment(booked.getId(), "Cleared");
            assertEquals(AppointmentStatus.COMPLETED,
                    scheduler.getAppointmentById(booked.getId()).orElseThrow().getStatus());

            MedicalRecord rx = repo.saveMedicalRecord(MedicalRecordFactory.createRecord(
                    MedicalRecordRequest.builder()
                            .patientId(p.getId())
                            .doctorId(d.getId())
                            .recordType(MedicalRecordType.PRESCRIPTION)
                            .title("Migraine Rx")
                            .recordDate(LocalDate.now())
                            .medicationName("Sumatriptan")
                            .dosage("50 mg")
                            .frequency("As needed")
                            .durationDays(10)
                            .build()
            ));
            assertNotNull(rx.getId());
            assertEquals(1, repo.findMedicalRecordsByPatient(p.getId()).size());
        } finally {
            if (d != null && d.getId() != null) {
                repo.deleteDoctor(d.getId());
            }
            if (p != null && p.getId() != null) {
                patientMgr.deletePatient(p.getId());
            }
        }
    }
}
