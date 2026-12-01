package com.clinic.factory;

import com.clinic.model.Cardiologist;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.GeneralPractitioner;
import com.clinic.model.Neurologist;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DoctorFactoryTest {

    @Test
    void createsCardiologistWithDefaultSpecialtyAttributes() {
        Doctor doctor = DoctorFactory.createDoctor(
                DoctorSpecialization.CARDIOLOGIST,
                1L,
                "Dr. Layla Hassan",
                "LIC-CARD-101",
                "01012345678"
        );

        assertInstanceOf(Cardiologist.class, doctor);
        assertEquals(DoctorSpecialization.CARDIOLOGIST, doctor.getSpecialization());
        assertEquals(30, doctor.getSlotMinutes());
        assertEquals(new BigDecimal("600.00"), doctor.getConsultationFee());
        assertTrue(doctor.getDiagnosticCapabilities().contains("ECG"));
        assertFalse(doctor.getWorkingDays().isEmpty());
    }

    @Test
    void createsNeurologistWithDefaultSpecialtyAttributes() {
        Doctor doctor = DoctorFactory.createDoctor(
                DoctorSpecialization.NEUROLOGIST,
                2L,
                "Dr. Omar Farouk",
                "LIC-NEUR-202",
                "01098765432"
        );

        assertInstanceOf(Neurologist.class, doctor);
        assertEquals(DoctorSpecialization.NEUROLOGIST, doctor.getSpecialization());
        assertEquals(45, doctor.getSlotMinutes());
        assertEquals(new BigDecimal("700.00"), doctor.getConsultationFee());
        assertTrue(doctor.getDiagnosticCapabilities().contains("EEG"));
    }

    @Test
    void createsGeneralPractitionerWithCustomScheduleAndFee() {
        Doctor doctor = DoctorFactory.createDoctor(
                DoctorSpecialization.GENERAL_PRACTITIONER,
                3L,
                "Dr. Mona Adel",
                "LIC-GP-303",
                "01122334455",
                new BigDecimal("350.00"),
                Set.of(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                10,
                16,
                20
        );

        assertInstanceOf(GeneralPractitioner.class, doctor);
        assertEquals(DoctorSpecialization.GENERAL_PRACTITIONER, doctor.getSpecialization());
        assertEquals(new BigDecimal("350.00"), doctor.getConsultationFee());
        assertEquals(20, doctor.getSlotMinutes());
        assertEquals(10, doctor.getStartHour());
        assertEquals(16, doctor.getEndHour());
        assertEquals(3, doctor.getWorkingDays().size());
    }

    @Test
    void parsesSpecializationFromDisplayNameOrCode() {
        assertEquals(DoctorSpecialization.CARDIOLOGIST, DoctorSpecialization.fromString("Cardiologist"));
        assertEquals(DoctorSpecialization.NEUROLOGIST, DoctorSpecialization.fromString("NEUROLOGIST"));
        assertEquals(DoctorSpecialization.GENERAL_PRACTITIONER, DoctorSpecialization.fromString("General Practitioner"));
        assertThrows(IllegalArgumentException.class, () -> DoctorSpecialization.fromString("Unknown"));
    }

    @Test
    void rejectsInvalidWorkingHoursOrBlankName() {
        assertThrows(IllegalArgumentException.class, () -> DoctorFactory.createDoctor(
                DoctorSpecialization.CARDIOLOGIST,
                null,
                "   ",
                "LIC-1",
                "0100"
        ));

        assertThrows(IllegalArgumentException.class, () -> DoctorFactory.createDoctor(
                DoctorSpecialization.NEUROLOGIST,
                null,
                "Dr. Test",
                "LIC-2",
                "0100",
                new BigDecimal("500.00"),
                Set.of(DayOfWeek.MONDAY),
                17,
                9,
                30
        ));
    }
}

