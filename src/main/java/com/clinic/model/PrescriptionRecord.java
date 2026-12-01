package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.time.LocalDate;

/**
 * Medical record representing a prescribed medication regimen.
 */
public class PrescriptionRecord extends MedicalRecord {

    private final String medicationName;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;

    public PrescriptionRecord(
            Long id,
            Long patientId,
            Long doctorId,
            String title,
            LocalDate recordDate,
            String summary,
            String medicationName,
            String dosage,
            String frequency,
            int durationDays,
            String instructions
    ) {
        super(id, patientId, doctorId, title, recordDate, summary);
        this.medicationName = ValidationUtils.requireNonBlank(medicationName, "Medication name");
        this.dosage = ValidationUtils.requireNonBlank(dosage, "Dosage");
        this.frequency = ValidationUtils.requireNonBlank(frequency, "Frequency");
        if (durationDays <= 0) {
            throw new IllegalArgumentException("Prescription duration must be at least 1 day.");
        }
        this.durationDays = durationDays;
        this.instructions = ValidationUtils.normalizeOptional(instructions);
    }

    @Override
    public MedicalRecordType getRecordType() {
        return MedicalRecordType.PRESCRIPTION;
    }

    @Override
    public String formatDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("Type: Prescription\n");
        sb.append("Date: ").append(getRecordDate()).append('\n');
        sb.append("Title: ").append(getTitle()).append('\n');
        sb.append("Medication: ").append(medicationName).append(" (").append(dosage).append(")\n");
        sb.append("Schedule: ").append(frequency).append(" for ").append(durationDays).append(" days\n");
        if (!instructions.isEmpty()) {
            sb.append("Instructions: ").append(instructions).append('\n');
        }
        if (!getSummary().isEmpty()) {
            sb.append("Notes: ").append(getSummary());
        }
        return sb.toString().trim();
    }

    @Override
    public String getHighlightLine() {
        return medicationName + " " + dosage + " (" + frequency + ")";
    }

    public String getMedicationName() {
        return medicationName;
    }

    public String getDosage() {
        return dosage;
    }

    public String getFrequency() {
        return frequency;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public String getInstructions() {
        return instructions;
    }
}

