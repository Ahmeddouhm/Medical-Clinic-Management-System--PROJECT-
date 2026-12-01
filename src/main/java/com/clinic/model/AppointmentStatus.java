package com.clinic.model;

/**
 * Lifecycle status of a clinic appointment.
 */
public enum AppointmentStatus {
    SCHEDULED("Scheduled"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String displayName;

    AppointmentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static AppointmentStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return SCHEDULED;
        }
        String normalized = value.trim();
        for (AppointmentStatus status : values()) {
            if (status.name().equalsIgnoreCase(normalized) || status.displayName.equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown appointment status: " + value);
    }

    @Override
    public String toString() {
        return displayName;
    }
}

