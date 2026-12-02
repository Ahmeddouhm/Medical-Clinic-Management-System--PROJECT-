package com.clinic.ui;

import com.clinic.persistence.InMemoryClinicRepository;
import com.clinic.persistence.SampleDataSeeder;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClinicAppControllerTest {

    @Test
    void bindsProvidedRepositoryToSingletons() {
        InMemoryClinicRepository repo = new InMemoryClinicRepository();
        SampleDataSeeder.seedIfEmpty(repo);

        ClinicAppController controller = new ClinicAppController(repo, false);

        assertFalse(controller.isPostgresConnected());
        assertSame(repo, controller.getActiveRepository());
        assertSame(repo, PatientDatabaseManager.getInstance().getRepository());
        assertFalse(PatientDatabaseManager.getInstance().getAllPatients().isEmpty());
        assertFalse(AppointmentSchedulingSystem.getInstance().getAllAppointments().isEmpty());
    }
}
