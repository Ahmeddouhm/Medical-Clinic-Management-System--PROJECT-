package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.time.LocalDate;

/**
 * Medical record representing a diagnostic laboratory test result.
 */
public class LabResultRecord extends MedicalRecord {

    private final String testName;
    private final String testValue;
    private final String unit;
    private final String referenceRange;
    private final boolean abnormal;

    public LabResultRecord(
            Long id,
            Long patientId,
            Long doctorId,
            String title,
            LocalDate recordDate,
            String summary,
            String testName,
            String testValue,
            String unit,
            String referenceRange,
            boolean abnormal
    ) {
        super(id, patientId, doctorId, title, recordDate, summary);
        this.testName = ValidationUtils.requireNonBlank(testName, "Test name");
        this.testValue = ValidationUtils.requireNonBlank(testValue, "Test value");
        this.unit = ValidationUtils.normalizeOptional(unit);
        this.referenceRange = ValidationUtils.normalizeOptional(referenceRange);
        this.abnormal = abnormal;
    }

    @Override
    public MedicalRecordType getRecordType() {
        return MedicalRecordType.LAB_RESULT;
    }

    @Override
    public String formatDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("Type: Lab Result\n");
        sb.append("Date: ").append(getRecordDate()).append('\n');
        sb.append("Title: ").append(getTitle()).append('\n');
        sb.append("Test: ").append(testName).append('\n');
        sb.append("Result: ").append(testValue);
        if (!unit.isEmpty()) {
            sb.append(' ').append(unit);
        }
        sb.append(abnormal ? " [ABNORMAL]" : " [NORMAL]").append('\n');
        if (!referenceRange.isEmpty()) {
            sb.append("Reference Range: ").append(referenceRange).append('\n');
        }
        if (!getSummary().isEmpty()) {
            sb.append("Interpretation: ").append(getSummary());
        }
        return sb.toString().trim();
    }

    @Override
    public String getHighlightLine() {
        String valueWithUnit = unit.isEmpty() ? testValue : testValue + " " + unit;
        return testName + ": " + valueWithUnit + (abnormal ? " [ABNORMAL]" : "");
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
}

