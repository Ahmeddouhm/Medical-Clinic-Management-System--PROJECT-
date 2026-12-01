package com.clinic.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceSupportTest {

    @Test
    void loadsSchemaSqlStatementsFromClasspath() {
        String sql = SchemaInitializer.loadSchemaSql();
        List<String> statements = SchemaInitializer.splitStatements(sql);
        assertEquals(5, statements.size());
        assertTrue(statements.stream().anyMatch(s -> s.contains("CREATE TABLE IF NOT EXISTS patients")));
        assertTrue(statements.stream().anyMatch(s -> s.contains("CREATE UNIQUE INDEX IF NOT EXISTS uq_active_doctor_slot")));
    }

    @Test
    void savesAndLoadsDatabaseConfigRoundTrip(@TempDir Path tempDir) throws Exception {
        Path cfgPath = tempDir.resolve("db.properties");
        DatabaseConfig original = new DatabaseConfig("127.0.0.1", 5433, "clinic_prod", "clinic_user", "s3cr3t");
        original.save(cfgPath);

        DatabaseConfig loaded = DatabaseConfig.load(cfgPath);
        assertEquals("127.0.0.1", loaded.getHost());
        assertEquals(5433, loaded.getPort());
        assertEquals("clinic_prod", loaded.getDatabaseName());
        assertEquals("clinic_user", loaded.getUsername());
        assertEquals("s3cr3t", loaded.getPassword());
        assertEquals("jdbc:postgresql://127.0.0.1:5433/clinic_prod", loaded.toJdbcUrl());
    }

    @Test
    void sampleDataSeederPopulatesOnceIdempotently() {
        InMemoryClinicRepository repo = new InMemoryClinicRepository();
        assertTrue(SampleDataSeeder.seedIfEmpty(repo));
        assertEquals(3, repo.findAllDoctors().size());
        assertEquals(3, repo.findAllPatients().size());
        assertEquals(3, repo.findAllAppointments().size());
        assertEquals(3, repo.findAllMedicalRecords().size());

        // Second call must be a no-op
        assertFalse(SampleDataSeeder.seedIfEmpty(repo));
        assertEquals(3, repo.findAllPatients().size());
    }
}

