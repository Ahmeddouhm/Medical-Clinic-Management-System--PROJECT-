package com.clinic.factory;

import com.clinic.model.MedicalRecordType;

import java.time.LocalDate;

/**
 * Parameter object carrying fields for {@link MedicalRecordFactory}.
 */
public final class MedicalRecordRequest {

    private final Long id;
    private final Long patientId;
    private final Long doctorId;
    private final MedicalRecordType recordType;
    private final String title;
    private final LocalDate recordDate;
    private final String summary;
    private final String diagnosis;
    private final String pastConditions;
    private final String familyHistory;
    private final String medicationName;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;
    private final String testName;
    private final String testValue;
    private final String unit;
    private final String referenceRange;
    private final boolean abnormal;

    private MedicalRecordRequest(Builder builder) {
        this.id = builder.id;
        this.patientId = builder.patientId;
        this.doctorId = builder.doctorId;
        this.recordType = builder.recordType;
        this.title = builder.title;
        this.recordDate = builder.recordDate;
        this.summary = builder.summary;
        this.diagnosis = builder.diagnosis;
        this.pastConditions = builder.pastConditions;
        this.familyHistory = builder.familyHistory;
        this.medicationName = builder.medicationName;
        this.dosage = builder.dosage;
        this.frequency = builder.frequency;
        this.durationDays = builder.durationDays;
        this.instructions = builder.instructions;
        this.testName = builder.testName;
        this.testValue = builder.testValue;
        this.unit = builder.unit;
        this.referenceRange = builder.referenceRange;
        this.abnormal = builder.abnormal;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getId() {
        return id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public MedicalRecordType getRecordType() {
        return recordType;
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

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getPastConditions() {
        return pastConditions;
    }

    public String getFamilyHistory() {
        return familyHistory;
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

    public String getTestName() {
        return testName;
    }

    public String getTestValue() {
        return testValue;
    }

    public String getUnit() {
        return unit;
    }

    public String getReferenceRange() {
        return referenceRange;
    }

    public boolean isAbnormal() {
        return abnormal;
    }

    /**
     * Fluent builder for {@link MedicalRecordRequest}.
     */
    public static final class Builder {
        private Long id;
        private Long patientId;
        private Long doctorId;
        private MedicalRecordType recordType;
        private String title;
        private LocalDate recordDate = LocalDate.now();
        private String summary;
        private String diagnosis;
        private String pastConditions;
        private String familyHistory;
        private String medicationName;
        private String dosage;
        private String frequency;
        private int durationDays;
        private String instructions;
        private String testName;
        private String testValue;
        private String unit;
        private String referenceRange;
        private boolean abnormal;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder patientId(Long patientId) {
            this.patientId = patientId;
            return this;
        }

        public Builder doctorId(Long doctorId) {
            this.doctorId = doctorId;
            return this;
        }

        public Builder recordType(MedicalRecordType recordType) {
            this.recordType = recordType;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder recordDate(LocalDate recordDate) {
            this.recordDate = recordDate;
            return this;
        }

        public Builder summary(String summary) {
            this.summary = summary;
            return this;
        }

        public Builder diagnosis(String diagnosis) {
            this.diagnosis = diagnosis;
            return this;
        }

        public Builder pastConditions(String pastConditions) {
            this.pastConditions = pastConditions;
            return this;
        }

        public Builder familyHistory(String familyHistory) {
            this.familyHistory = familyHistory;
            return this;
        }

        public Builder medicationName(String medicationName) {
            this.medicationName = medicationName;
            return this;
        }

        public Builder dosage(String dosage) {
            this.dosage = dosage;
            return this;
        }

        public Builder frequency(String frequency) {
            this.frequency = frequency;
            return this;
        }

        public Builder durationDays(int durationDays) {
            this.durationDays = durationDays;
            return this;
        }

        public Builder instructions(String instructions) {
            this.instructions = instructions;
            return this;
        }

        public Builder testName(String testName) {
            this.testName = testName;
            return this;
        }

        public Builder testValue(String testValue) {
            this.testValue = testValue;
            return this;
        }

        public Builder unit(String unit) {
            this.unit = unit;
            return this;
        }

        public Builder referenceRange(String referenceRange) {
            this.referenceRange = referenceRange;
            return this;
        }

        public Builder abnormal(boolean abnormal) {
            this.abnormal = abnormal;
            return this;
        }

        public MedicalRecordRequest build() {
            return new MedicalRecordRequest(this);
        }
    }
}

