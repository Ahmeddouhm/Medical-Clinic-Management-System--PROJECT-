package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.time.LocalDate;

/**
 * Abstract base entity for all clinical medical records.
 */
public abstract class MedicalRecord {

    private Long id;
    private final Long patientId;
    private final Long doctorId;
    private final String title;
    private final LocalDate recordDate;
    private final String summary;

    protected MedicalRecord(
            Long id,
            Long patientId,
            Long doctorId,
            String title,
            LocalDate recordDate,
            String summary
    ) {
        if (patientId == null || patientId <= 0) {
            throw new IllegalArgumentException("Valid patientId is required for a medical record.");
        }
        if (recordDate == null) {
            throw new IllegalArgumentException("Record date is required.");
        }
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.title = ValidationUtils.requireNonBlank(title, "Record title");
        this.recordDate = recordDate;
        this.summary = ValidationUtils.normalizeOptional(summary);
    }

    public abstract MedicalRecordType getRecordType();

    public abstract String formatDetails();

    public abstract String getHighlightLine();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getRecordDate() {
        return recordDate;
    }

    public String getSummary() {
        return summary;
    }
}

