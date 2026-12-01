package com.clinic.model;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Supported doctor specializations with default clinical and scheduling metadata.
 */
public enum DoctorSpecialization {
    CARDIOLOGIST(
            "Cardiologist",
            new BigDecimal("600.00"),
            30,
            9,
            17,
            EnumSet.of(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
            "Cardiovascular health, hypertension, arrhythmias, and heart failure management",
            List.of("ECG", "Echocardiogram", "Stress Test", "Holter Monitoring")
    ),
    NEUROLOGIST(
            "Neurologist",
            new BigDecimal("700.00"),
            45,
            10,
            18,
            EnumSet.of(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
            "Brain, spinal cord, peripheral nerve disorders, migraines, and seizure care",
            List.of("EEG", "EMG", "Nerve Conduction Study", "Cognitive Assessment")
    ),
    GENERAL_PRACTITIONER(
            "General Practitioner",
            new BigDecimal("300.00"),
            20,
            8,
            16,
            EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
            "Primary care, preventive screenings, acute illness triage, and chronic care coordination",
            List.of("General Physical Exam", "Blood Pressure Screening", "Rapid Triage", "Preventive Lab Order")
    );

    private final String displayName;
    private final BigDecimal defaultFee;
    private final int defaultSlotMinutes;
    private final int defaultStartHour;
    private final int defaultEndHour;
    private final Set<DayOfWeek> defaultWorkingDays;
    private final String clinicalFocus;
    private final List<String> diagnosticCapabilities;

    DoctorSpecialization(
            String displayName,
            BigDecimal defaultFee,
            int defaultSlotMinutes,
            int defaultStartHour,
            int defaultEndHour,
            Set<DayOfWeek> defaultWorkingDays,
            String clinicalFocus,
            List<String> diagnosticCapabilities
    ) {
        this.displayName = displayName;
        this.defaultFee = defaultFee;
        this.defaultSlotMinutes = defaultSlotMinutes;
        this.defaultStartHour = defaultStartHour;
        this.defaultEndHour = defaultEndHour;
        this.defaultWorkingDays = Set.copyOf(defaultWorkingDays);
        this.clinicalFocus = clinicalFocus;
        this.diagnosticCapabilities = List.copyOf(diagnosticCapabilities);
    }

    public String getDisplayName() {
        return displayName;
    }

    public BigDecimal getDefaultFee() {
        return defaultFee;
    }

    public int getDefaultSlotMinutes() {
        return defaultSlotMinutes;
    }

    public int getDefaultStartHour() {
        return defaultStartHour;
    }

    public int getDefaultEndHour() {
        return defaultEndHour;
    }

    public Set<DayOfWeek> getDefaultWorkingDays() {
        return defaultWorkingDays;
    }

    public String getClinicalFocus() {
        return clinicalFocus;
    }

    public List<String> getDiagnosticCapabilities() {
        return diagnosticCapabilities;
    }

    /**
     * Parses a specialization from either enum name or human-readable display name.
     */
    public static DoctorSpecialization fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Doctor specialization cannot be blank.");
        }
        String normalized = value.trim();
        for (DoctorSpecialization spec : values()) {
            if (spec.name().equalsIgnoreCase(normalized) || spec.displayName.equalsIgnoreCase(normalized)) {
                return spec;
            }
        }
        throw new IllegalArgumentException("Unknown doctor specialization: " + value);
    }

    @Override
    public String toString() {
        return displayName;
    }
}

