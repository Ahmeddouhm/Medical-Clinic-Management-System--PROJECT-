package com.clinic.singleton;

import com.clinic.model.Patient;
import com.clinic.persistence.InMemoryClinicRepository;
import com.clinic.persistence.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class PatientDatabaseManagerTest {

    private PatientDatabaseManager manager;

    @BeforeEach
    void setUp() {
        manager = PatientDatabaseManager.getInstance();
        manager.setRepository(new InMemoryClinicRepository());
    }

    @Test
    void getInstanceReturnsSameSingletonReference() {
        PatientDatabaseManager first = PatientDatabaseManager.getInstance();
        PatientDatabaseManager second = PatientDatabaseManager.getInstance();
        assertSame(first, second);
    }

    @Test
    void registersSearchesUpdatesAndDeletesPatients() {
        Patient created = manager.registerPatient(new Patient(
                null,
                "Youssef Mansour",
                LocalDate.of(1992, 4, 15),
                "Male",
                "01055566677",
                "youssef@example.com",
                "Cairo",
                "O+",
                "Penicillin"
        ));

        assertNotNull(created.getId());
        assertEquals(1, manager.getAllPatients().size());
        assertEquals(1, manager.searchPatients("mansour").size());
        assertEquals(1, manager.searchPatients("010555").size());

        Patient updated = new Patient(
                created.getId(),
                "Youssef M. Mansour",
                created.getDateOfBirth(),
                created.getGender(),
                "01099988877",
                created.getEmail(),
                "Giza",
                created.getBloodType(),
                created.getAllergies()
        );
        manager.updatePatient(updated);

        Patient fetched = manager.getPatientById(created.getId()).orElseThrow();
        assertEquals("Youssef M. Mansour", fetched.getFullName());
        assertEquals("Giza", fetched.getAddress());

        manager.deletePatient(created.getId());
        assertTrue(manager.getAllPatients().isEmpty());
    }

    @Test
    void rejectsFutureBirthDateOrInvalidFields() {
        assertThrows(IllegalArgumentException.class, () -> manager.registerPatient(new Patient(
                null,
                "Future Baby",
                LocalDate.now().plusDays(1),
                "Female",
                "01000000000",
                "",
                "",
                "A+",
                ""
        )));
    }

    @Test
    void handlesConcurrentPatientRegistrationsConsistently() throws Exception {
        int threads = 10;
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Callable<Patient>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int idx = i;
                tasks.add(() -> manager.registerPatient(new Patient(
                        null,
                        "Patient " + idx,
                        LocalDate.of(1990, 1, 1),
                        "Male",
                        "010000000" + idx,
                        "p" + idx + "@clinic.test",
                        "Cairo",
                        "A+",
                        "None"
                )));
            }
            List<Future<Patient>> futures = pool.invokeAll(tasks);
            for (Future<Patient> f : futures) {
                assertNotNull(f.get().getId());
            }
        }
        assertEquals(threads, manager.getAllPatients().size());
    }

    @Test
    void acceptsSegregatedPatientRepositoryAbstraction() {
        PatientRepository patientOnlyRepo = new InMemoryClinicRepository();
        manager.setRepository(patientOnlyRepo);
        assertSame(patientOnlyRepo, manager.getRepository());
    }
}

