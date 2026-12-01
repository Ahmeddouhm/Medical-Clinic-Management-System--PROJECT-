package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Domain entity representing a scheduled clinic appointment.
 */
public class Appointment {

    private Long id;
    private final Long patientId;
    private final Long doctorId;
    private final LocalDate appointmentDate;
    private final LocalTime timeSlot;
    private AppointmentStatus status;
    private final String reason;
    private String notes;

    public Appointment(
            Long id,
            Long patientId,
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime timeSlot,
            AppointmentStatus status,
            String reason,
            String notes
    ) {
        if (patientId == null || patientId <= 0) {
            throw new IllegalArgumentException("Valid patientId is required.");
        }
        if (doctorId == null || doctorId <= 0) {
            throw new IllegalArgumentException("Valid doctorId is required.");
        }
        if (appointmentDate == null) {
            throw new IllegalArgumentException("Appointment date is required.");
        }
        if (timeSlot == null) {
            throw new IllegalArgumentException("Time slot is required.");
        }
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentDate = appointmentDate;
        this.timeSlot = timeSlot;
        this.status = status == null ? AppointmentStatus.SCHEDULED : status;
        this.reason = ValidationUtils.requireNonBlank(reason, "Appointment reason");
        this.notes = ValidationUtils.normalizeOptional(notes);
    }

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

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public LocalTime getTimeSlot() {
        return timeSlot;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = ValidationUtils.normalizeOptional(notes);
    }
}

