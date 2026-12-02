package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Abstract base class representing a clinic doctor instantiated by {@link com.clinic.factory.DoctorFactory}.
 */
public abstract class Doctor {

    private Long id;
    private String fullName;
    private String licenseNumber;
    private String phone;
    private BigDecimal consultationFee;
    private Set<DayOfWeek> workingDays;
    private int startHour;
    private int endHour;
    private int slotMinutes;

    protected Doctor(
            Long id,
            String fullName,
            String licenseNumber,
            String phone,
            BigDecimal consultationFee,
            Set<DayOfWeek> workingDays,
            int startHour,
            int endHour,
            int slotMinutes
    ) {
        this.id = id;
        this.fullName = ValidationUtils.requireNonBlank(fullName, "Doctor full name");
        this.licenseNumber = ValidationUtils.requireNonBlank(licenseNumber, "License number");
        this.phone = ValidationUtils.requireNonBlank(phone, "Phone");
        if (consultationFee == null || consultationFee.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Consultation fee must be greater than zero.");
        }
        if (workingDays == null || workingDays.isEmpty()) {
            throw new IllegalArgumentException("Doctor must have at least one working day.");
        }
        if (startHour < 0 || startHour > 23 || endHour <= startHour || endHour > 24) {
            throw new IllegalArgumentException("Working hours must have 0 <= startHour < endHour <= 24.");
        }
        if (slotMinutes <= 0 || slotMinutes > 120) {
            throw new IllegalArgumentException("Slot duration must be between 1 and 120 minutes.");
        }
        this.consultationFee = consultationFee;
        this.workingDays = Collections.unmodifiableSet(EnumSet.copyOf(workingDays));
        this.startHour = startHour;
        this.endHour = endHour;
        this.slotMinutes = slotMinutes;
    }

    public abstract DoctorSpecialization getSpecialization();

    public String getClinicalFocus() {
        return getSpecialization().getClinicalFocus();
    }

    public List<String> getDiagnosticCapabilities() {
        return getSpecialization().getDiagnosticCapabilities();
    }

    public boolean worksOn(DayOfWeek dayOfWeek) {
        return workingDays.contains(dayOfWeek);
    }

    public String formatWorkingDays() {
        StringBuilder sb = new StringBuilder();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (workingDays.contains(day)) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(day.name().substring(0, 3));
            }
        }
        return sb.toString();
    }

    public String serializeWorkingDays() {
        StringBuilder sb = new StringBuilder();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (workingDays.contains(day)) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(day.name());
            }
        }
        return sb.toString();
    }

    public static Set<DayOfWeek> parseWorkingDays(String serialized) {
        String text = ValidationUtils.requireNonBlank(serialized, "Working days");
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String token : text.split(",")) {
            String trimmed = token.trim().toUpperCase();
            if (!trimmed.isEmpty()) {
                days.add(DayOfWeek.valueOf(trimmed));
            }
        }
        return days;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public String getPhone() {
        return phone;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public Set<DayOfWeek> getWorkingDays() {
        return workingDays;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getEndHour() {
        return endHour;
    }

    public int getSlotMinutes() {
        return slotMinutes;
    }

    @Override
    public String toString() {
        return fullName + " (" + getSpecialization().getDisplayName() + ")";
    }
}

