package com.clinic.util;

/**
 * Shared input validation helpers used across factories, singletons, and repositories.
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    /**
     * Ensures a required text field is non-null and non-blank, returning its trimmed value.
     */
    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required and cannot be blank.");
        }
        return value.trim();
    }

    /**
     * Normalizes optional text to trimmed string or empty string when null.
     */
    public static String normalizeOptional(String value) {
        return value == null ? "" : value.trim();
    }
}

