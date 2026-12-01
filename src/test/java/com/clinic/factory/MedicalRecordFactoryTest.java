package com.clinic.factory;

import com.clinic.model.LabResultRecord;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.PatientHistoryRecord;
import com.clinic.model.PrescriptionRecord;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class MedicalRecordFactoryTest {

    @Test
    void createsPatientHistoryRecordWithDiagnosisAndHistory() {
        MedicalRecordRequest request = MedicalRecordRequest.builder()
                .patientId(10L)
                .doctorId(2L)
                .recordType(MedicalRecordType.PATIENT_HISTORY)
                .title("Initial Cardiac Evaluation")
                .recordDate(LocalDate.of(2026, 12, 1))
                .summary("Patient reported mild chest tightness during exercise.")
                .diagnosis("Mild Stable Angina")
                .pastConditions("Hypertension (2021)")
                .familyHistory("Father had CAD at 58")
                .build();

        MedicalRecord record = MedicalRecordFactory.createRecord(request);

        assertInstanceOf(PatientHistoryRecord.class, record);
        assertEquals(MedicalRecordType.PATIENT_HISTORY, record.getRecordType());
        PatientHistoryRecord history = (PatientHistoryRecord) record;
        assertEquals("Mild Stable Angina", history.getDiagnosis());
        assertTrue(record.formatDetails().contains("Hypertension"));
    }

    @Test
    void createsPrescriptionRecordWithMedicationFields() {
        MedicalRecordRequest request = MedicalRecordRequest.builder()
                .patientId(10L)
                .doctorId(3L)
                .recordType(MedicalRecordType.PRESCRIPTION)
                .title("Hypertension Maintenance Rx")
                .recordDate(LocalDate.of(2026, 12, 1))
                .summary("Once-daily ACE inhibitor regimen.")
                .medicationName("Lisinopril")
                .dosage("10 mg")
                .frequency("Once daily")
                .durationDays(30)
                .instructions("Take in the morning with water.")
                .build();

        MedicalRecord record = MedicalRecordFactory.createRecord(request);

        assertInstanceOf(PrescriptionRecord.class, record);
        assertEquals(MedicalRecordType.PRESCRIPTION, record.getRecordType());
        PrescriptionRecord rx = (PrescriptionRecord) record;
        assertEquals("Lisinopril", rx.getMedicationName());
        assertEquals(30, rx.getDurationDays());
        assertTrue(record.formatDetails().contains("10 mg"));
    }

    @Test
    void createsLabResultRecordAndFlagsAbnormalValues() {
        MedicalRecordRequest request = MedicalRecordRequest.builder()
                .patientId(10L)
                .doctorId(2L)
                .recordType(MedicalRecordType.LAB_RESULT)
                .title("Fasting Lipid Panel")
                .recordDate(LocalDate.of(2026, 12, 1))
                .summary("Elevated LDL cholesterol.")
                .testName("LDL Cholesterol")
                .testValue("168")
                .unit("mg/dL")
                .referenceRange("< 100 mg/dL")
                .abnormal(true)
                .build();

        MedicalRecord record = MedicalRecordFactory.createRecord(request);

        assertInstanceOf(LabResultRecord.class, record);
        assertEquals(MedicalRecordType.LAB_RESULT, record.getRecordType());
        LabResultRecord lab = (LabResultRecord) record;
        assertTrue(lab.isAbnormal());
        assertTrue(record.formatDetails().contains("ABNORMAL"));
    }

    @Test
    void rejectsMissingRequiredFieldsPerRecordType() {
        MedicalRecordRequest missingMedication = MedicalRecordRequest.builder()
                .patientId(10L)
                .recordType(MedicalRecordType.PRESCRIPTION)
                .title("Empty Rx")
                .recordDate(LocalDate.now())
                .build();

        assertThrows(IllegalArgumentException.class, () -> MedicalRecordFactory.createRecord(missingMedication));

        MedicalRecordRequest missingLabTest = MedicalRecordRequest.builder()
                .patientId(10L)
                .recordType(MedicalRecordType.LAB_RESULT)
                .title("Empty Lab")
                .recordDate(LocalDate.now())
                .build();

        assertThrows(IllegalArgumentException.class, () -> MedicalRecordFactory.createRecord(missingLabTest));

        MedicalRecordRequest missingDiagnosis = MedicalRecordRequest.builder()
                .patientId(10L)
                .recordType(MedicalRecordType.PATIENT_HISTORY)
                .title("Empty History")
                .recordDate(LocalDate.now())
                .build();

        assertThrows(IllegalArgumentException.class, () -> MedicalRecordFactory.createRecord(missingDiagnosis));
        assertThrows(IllegalArgumentException.class, () -> MedicalRecordFactory.createRecord(null));
    }
}

