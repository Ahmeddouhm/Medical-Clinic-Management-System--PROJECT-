package com.clinic.ui;

import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClinicAppControllerTest {

    @Test
    void initializesInMemoryRepositoryWithSampleDataAndBindsSingletons() {
        ClinicAppController controller = new ClinicAppController();

        assertFalse(controller.isPostgresConnected());
        assertSame(controller.getActiveRepository(), PatientDatabaseManager.getInstance().getRepository());
        assertFalse(PatientDatabaseManager.getInstance().getAllPatients().isEmpty());
        assertFalse(AppointmentSchedulingSystem.getInstance().getAllAppointments().isEmpty());
        assertFalse(controller.getActiveRepository().findAllDoctors().isEmpty());
        assertFalse(controller.getActiveRepository().findAllMedicalRecords().isEmpty());
    }
}

