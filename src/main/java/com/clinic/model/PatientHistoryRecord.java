package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.time.LocalDate;

/**
 * Medical record capturing longitudinal patient history, diagnosis, and family background.
 */
public class PatientHistoryRecord extends MedicalRecord {

    private final String diagnosis;
    private final String pastConditions;
    private final String familyHistory;

    public PatientHistoryRecord(
            Long id,
            Long patientId,
            Long doctorId,
            String title,
            LocalDate recordDate,
            String summary,
            String diagnosis,
            String pastConditions,
            String familyHistory
    ) {
        super(id, patientId, doctorId, title, recordDate, summary);
        this.diagnosis = ValidationUtils.requireNonBlank(diagnosis, "Diagnosis");
        this.pastConditions = ValidationUtils.normalizeOptional(pastConditions);
        this.familyHistory = ValidationUtils.normalizeOptional(familyHistory);
    }

    @Override
    public MedicalRecordType getRecordType() {
        return MedicalRecordType.PATIENT_HISTORY;
    }

    @Override
    public String formatDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("Type: Patient History\n");
        sb.append("Date: ").append(getRecordDate()).append('\n');
        sb.append("Title: ").append(getTitle()).append('\n');
        sb.append("Diagnosis: ").append(diagnosis).append('\n');
        if (!pastConditions.isEmpty()) {
            sb.append("Past Conditions: ").append(pastConditions).append('\n');
        }
        if (!familyHistory.isEmpty()) {
            sb.append("Family History: ").append(familyHistory).append('\n');
        }
        if (!getSummary().isEmpty()) {
            sb.append("Clinical Notes: ").append(getSummary());
        }
        return sb.toString().trim();
    }

    @Override
    public String getHighlightLine() {
        return "Dx: " + diagnosis;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getPastConditions() {
        return pastConditions;
    }

    public String getFamilyHistory() {
        return familyHistory;
    }
}

