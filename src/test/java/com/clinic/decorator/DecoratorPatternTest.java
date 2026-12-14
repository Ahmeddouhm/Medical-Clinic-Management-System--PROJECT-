package com.clinic.decorator;

import com.clinic.factory.MedicalRecordFactory;
import com.clinic.factory.MedicalRecordRequest;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DecoratorPatternTest {

    @Test
    void stacksUrgentAndConfidentialDecoratorsWithoutChangingUnderlyingRecord() {
        MedicalRecord base = MedicalRecordFactory.createRecord(
                new MedicalRecordRequest()
                        .patientId(1L)
                        .doctorId(2L)
                        .recordType(MedicalRecordType.PATIENT_HISTORY)
                        .title("Cardiac Consult")
                        .recordDate(LocalDate.of(2026, 12, 1))
                        .diagnosis("Arrhythmia")
                        .summary("Sensitive private note about stress")
        );

        MedicalRecord urgent = new UrgentRecordDecorator(base);
        assertTrue(urgent.getHighlightLine().startsWith("[URGENT]"));
        assertTrue(urgent.formatDetails().contains("URGENT CLINICAL REVIEW REQUIRED"));
        assertEquals(MedicalRecordType.PATIENT_HISTORY, urgent.getRecordType());

        MedicalRecord confidentialUrgent = new UrgentRecordDecorator(new ConfidentialRecordDecorator(base));
        String details = confidentialUrgent.formatDetails();
        assertTrue(details.contains("URGENT CLINICAL REVIEW REQUIRED"));
        assertTrue(details.contains("CONFIDENTIAL - RESTRICTED ACCESS"));
        assertTrue(details.contains("[Hidden in confidential view]"));
        assertFalse(details.contains("Sensitive private note about stress"));
        assertTrue(confidentialUrgent.getHighlightLine().contains("[URGENT]"));
        assertTrue(confidentialUrgent.getHighlightLine().contains("[CONFIDENTIAL]"));
    }

    @Test
    void confidentialDecoratorDoesNotCorruptMatchingNumbersOrFields() {
        MedicalRecord lab = MedicalRecordFactory.createRecord(
                new MedicalRecordRequest()
                        .patientId(1L)
                        .recordType(MedicalRecordType.LAB_RESULT)
                        .title("A1c Result")
                        .recordDate(LocalDate.of(2026, 12, 1))
                        .testName("Hemoglobin A1c")
                        .testValue("7.4")
                        .unit("%")
                        .summary("7.4")
        );

        MedicalRecord confidential = new ConfidentialRecordDecorator(lab);
        String details = confidential.formatDetails();
        assertTrue(details.contains("Result: 7.4 %"));
        assertTrue(details.contains("Interpretation: [Hidden in confidential view]"));
    }

    @Test
    void rejectsNullWrappedRecord() {
        assertThrows(NullPointerException.class, () -> new UrgentRecordDecorator(null));
        assertThrows(NullPointerException.class, () -> new ConfidentialRecordDecorator(null));
    }
}

