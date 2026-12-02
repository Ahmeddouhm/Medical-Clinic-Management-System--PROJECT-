package com.clinic.factory;

import com.clinic.model.MedicalRecordType;

import java.time.LocalDate;

/**
 * Parameter object carrying the fields needed by {@link MedicalRecordFactory}.
 */
public final class MedicalRecordRequest {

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

    public static MedicalRecordRequest builder() {
        return new MedicalRecordRequest();
    }

    public MedicalRecordRequest build() {
        return this;
    }

    public MedicalRecordRequest id(Long id) { this.id = id; return this; }
    public MedicalRecordRequest patientId(Long patientId) { this.patientId = patientId; return this; }
    public MedicalRecordRequest doctorId(Long doctorId) { this.doctorId = doctorId; return this; }
    public MedicalRecordRequest recordType(MedicalRecordType recordType) { this.recordType = recordType; return this; }
    public MedicalRecordRequest title(String title) { this.title = title; return this; }
    public MedicalRecordRequest recordDate(LocalDate recordDate) { this.recordDate = recordDate; return this; }
    public MedicalRecordRequest summary(String summary) { this.summary = summary; return this; }
    public MedicalRecordRequest diagnosis(String diagnosis) { this.diagnosis = diagnosis; return this; }
    public MedicalRecordRequest pastConditions(String pastConditions) { this.pastConditions = pastConditions; return this; }
    public MedicalRecordRequest familyHistory(String familyHistory) { this.familyHistory = familyHistory; return this; }
    public MedicalRecordRequest medicationName(String medicationName) { this.medicationName = medicationName; return this; }
    public MedicalRecordRequest dosage(String dosage) { this.dosage = dosage; return this; }
    public MedicalRecordRequest frequency(String frequency) { this.frequency = frequency; return this; }
    public MedicalRecordRequest durationDays(int durationDays) { this.durationDays = durationDays; return this; }
    public MedicalRecordRequest instructions(String instructions) { this.instructions = instructions; return this; }
    public MedicalRecordRequest testName(String testName) { this.testName = testName; return this; }
    public MedicalRecordRequest testValue(String testValue) { this.testValue = testValue; return this; }
    public MedicalRecordRequest unit(String unit) { this.unit = unit; return this; }
    public MedicalRecordRequest referenceRange(String referenceRange) { this.referenceRange = referenceRange; return this; }
    public MedicalRecordRequest abnormal(boolean abnormal) { this.abnormal = abnormal; return this; }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public Long getDoctorId() { return doctorId; }
    public MedicalRecordType getRecordType() { return recordType; }
    public String getTitle() { return title; }
    public LocalDate getRecordDate() { return recordDate; }
    public String getSummary() { return summary; }
    public String getDiagnosis() { return diagnosis; }
    public String getPastConditions() { return pastConditions; }
    public String getFamilyHistory() { return familyHistory; }
    public String getMedicationName() { return medicationName; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public int getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
    public String getTestName() { return testName; }
    public String getTestValue() { return testValue; }
    public String getUnit() { return unit; }
    public String getReferenceRange() { return referenceRange; }
    public boolean isAbnormal() { return abnormal; }
}
