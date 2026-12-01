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
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests exercising {@link DatabaseConnectionManager} and {@link PostgresClinicRepository}
 * against a temporary local PostgreSQL database when local credentials are available.
 */
class PostgresClinicRepositoryIntegrationTest {

    private static final String TEST_DB = "clinic_integration_test_db";
    private static DatabaseConfig baseConfig;
    private static DatabaseConfig testDbConfig;
    private static boolean postgresAvailable = false;

    @BeforeAll
    static void setUpDatabase() {
        Assumptions.assumeTrue(Files.exists(DatabaseConfig.DEFAULT_CONFIG_PATH),
                "Skipping live Postgres test: config/db.properties not present.");
        baseConfig = DatabaseConfig.load(DatabaseConfig.DEFAULT_CONFIG_PATH);
        testDbConfig = new DatabaseConfig(
                baseConfig.getHost(),
                baseConfig.getPort(),
                TEST_DB,
                baseConfig.getUsername(),
                baseConfig.getPassword()
        );
        try (Connection conn = DriverManager.getConnection(
                testDbConfig.toMaintenanceJdbcUrl(), testDbConfig.getUsername(), testDbConfig.getPassword());
             Statement stmt = conn.createStatement()) {
            stmt.execute("DROP DATABASE IF EXISTS \"" + TEST_DB + "\"");
            postgresAvailable = true;
        } catch (Exception ex) {
            Assumptions.assumeTrue(false, "Skipping live Postgres test: " + ex.getMessage());
        }
    }

    @AfterAll
    static void tearDownDatabase() {
        if (!postgresAvailable) {
            return;
        }
        try (Connection conn = DriverManager.getConnection(
                testDbConfig.toMaintenanceJdbcUrl(), testDbConfig.getUsername(), testDbConfig.getPassword());
             Statement stmt = conn.createStatement()) {
            stmt.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '" + TEST_DB + "'");
            stmt.execute("DROP DATABASE IF EXISTS \"" + TEST_DB + "\"");
        } catch (Exception ignored) {
            // Best-effort cleanup
        }
        // Rebind Singletons back to In-Memory so other tests stay isolated
        InMemoryClinicRepository memory = new InMemoryClinicRepository();
        PatientDatabaseManager.getInstance().setRepository(memory);
        AppointmentSchedulingSystem.getInstance().setRepository(memory);
    }

    @Test
    void createsDatabaseSchemaAndRunsFullCrudRoundTrip() throws Exception {
        DatabaseConnectionManager mgr = new DatabaseConnectionManager(testDbConfig);

        DatabaseConnectionManager.TestResult beforeCreate = mgr.testServerAndDatabase();
        assertFalse(beforeCreate.databaseExists());
        assertFalse(beforeCreate.schemaReady());

        mgr.ensureDatabaseAndSchema();
        mgr.verifySchemaExists();

        DatabaseConnectionManager.TestResult afterCreate = mgr.testServerAndDatabase();
        assertTrue(afterCreate.databaseExists());
        assertTrue(afterCreate.schemaReady());

        PostgresClinicRepository repo = new PostgresClinicRepository(mgr);
        assertTrue(SampleDataSeeder.seedIfEmpty(repo));
        assertFalse(SampleDataSeeder.seedIfEmpty(repo));

        PatientDatabaseManager patientMgr = PatientDatabaseManager.getInstance();
        AppointmentSchedulingSystem scheduler = AppointmentSchedulingSystem.getInstance();
        patientMgr.setRepository(repo);
        scheduler.setRepository(repo);

        Patient p = patientMgr.registerPatient(new Patient(
                null, "Heba Adel", LocalDate.of(1993, 2, 12), "Female",
                "01012340000", "heba@test.com", "Cairo", "A+", "None"
        ));
        assertNotNull(p.getId());
        assertEquals(1, patientMgr.searchPatients("Heba").size());

        Doctor d = repo.saveDoctor(DoctorFactory.createDoctor(
                DoctorSpecialization.NEUROLOGIST, null, "Dr. Karim Zaki", "PG-NEUR-999", "01099990000"
        ));
        assertNotNull(d.getId());

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        List<LocalTime> slots = scheduler.getAvailableSlots(d.getId(), nextMonday);
        assertFalse(slots.isEmpty());

        Appointment booked = scheduler.bookAppointment(p.getId(), d.getId(), nextMonday, slots.get(0), "Headache check");
        assertEquals(AppointmentStatus.SCHEDULED, booked.getStatus());

        assertThrows(IllegalStateException.class, () ->
                scheduler.bookAppointment(p.getId(), d.getId(), nextMonday, slots.get(0), "Double book"));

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
    }
}

