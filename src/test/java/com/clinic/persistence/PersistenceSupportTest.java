package com.clinic.persistence;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceSupportTest {

    @Test
    void databaseConnectionDefinesPostgresConnectionString() {
        assertNotNull(DatabaseConnection.CONNECTION_STRING);
        assertTrue(DatabaseConnection.CONNECTION_STRING.startsWith("jdbc:postgresql://"));
    }

    @Test
    void sampleDataSeederPopulatesOnceIdempotently() {
        InMemoryClinicRepository repo = new InMemoryClinicRepository();
        assertTrue(SampleDataSeeder.seedIfEmpty(repo));
        assertEquals(3, repo.findAllDoctors().size());
        assertEquals(3, repo.findAllPatients().size());
        assertEquals(3, repo.findAllAppointments().size());
        assertEquals(3, repo.findAllMedicalRecords().size());

        assertFalse(SampleDataSeeder.seedIfEmpty(repo));
        assertEquals(3, repo.findAllPatients().size());
    }
}
