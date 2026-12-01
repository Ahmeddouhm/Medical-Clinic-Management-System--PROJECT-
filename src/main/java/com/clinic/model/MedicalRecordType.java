package com.clinic.model;

/**
 * Supported types of medical records created by {@link com.clinic.factory.MedicalRecordFactory}.
 */
public enum MedicalRecordType {
    PATIENT_HISTORY("Patient History"),
    PRESCRIPTION("Prescription"),
    LAB_RESULT("Lab Result");

    private final String displayName;

    MedicalRecordType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a record type from either enum code or display name.
     */
    public static MedicalRecordType fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Medical record type cannot be blank.");
        }
        String normalized = value.trim();
        for (MedicalRecordType type : values()) {
            if (type.name().equalsIgnoreCase(normalized) || type.displayName.equalsIgnoreCase(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown medical record type: " + value);
    }

    @Override
    public String toString() {
        return displayName;
    }
}

