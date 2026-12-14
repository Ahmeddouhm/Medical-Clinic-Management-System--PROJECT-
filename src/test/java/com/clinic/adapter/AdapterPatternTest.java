package com.clinic.adapter;

import com.clinic.model.LabResultRecord;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.persistence.InMemoryClinicRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AdapterPatternTest {

    @Test
    void adaptsExternalLabReportIntoSaveableLabResultRecord() {
        ExternalLabReport external = new ExternalLabReport(
                "HBA1C",
                "Hemoglobin A1c",
                7.4,
                "%",
                "4.0 - 5.6 %",
                true,
                "2026-12-10",
                "Elevated A1c from partner lab"
        );

        MedicalRecord adapted = new ExternalLabReportAdapter(5L, 2L, external);

        assertEquals(MedicalRecordType.LAB_RESULT, adapted.getRecordType());
        assertEquals(LocalDate.of(2026, 12, 10), adapted.getRecordDate());
        assertTrue(adapted.getTitle().contains("HBA1C"));
        assertInstanceOf(LabResultRecord.class, adapted);

        LabResultRecord lab = (LabResultRecord) adapted;
        assertEquals("Hemoglobin A1c", lab.getTestName());
        assertEquals("7.4", lab.getTestValue());
        assertEquals("%", lab.getUnit());
        assertTrue(lab.isAbnormal());

        InMemoryClinicRepository repo = new InMemoryClinicRepository();
        MedicalRecord saved = repo.saveMedicalRecord(adapted);
        assertNotNull(saved.getId());
        assertEquals(1, repo.findMedicalRecordsByPatient(5L).size());
    }

    @Test
    void rejectsNullReportOrBlankTestCode() {
        assertThrows(IllegalArgumentException.class, () -> new ExternalLabReportAdapter(5L, null, null));

        ExternalLabReport blankCode = new ExternalLabReport(
                "   ", "Glucose", 95.0, "mg/dL", "70-99", false, "2026-12-10", "Normal");
        assertThrows(IllegalArgumentException.class, () -> new ExternalLabReportAdapter(5L, null, blankCode));
    }
}

