package com.clinic.singleton;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.persistence.ClinicRepository;
import com.clinic.persistence.InMemoryClinicRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Singleton Pattern: checks doctor availability and books appointments consistently across all users.
 */
public final class AppointmentSchedulingSystem {

    private static AppointmentSchedulingSystem instance;
    private ClinicRepository repository;

    private AppointmentSchedulingSystem() {
        this.repository = new InMemoryClinicRepository();
    }

    /** Returns the single shared {@link AppointmentSchedulingSystem} instance. */
    public static synchronized AppointmentSchedulingSystem getInstance() {
        if (instance == null) {
            instance = new AppointmentSchedulingSystem();
        }
        return instance;
    }

    public synchronized void setRepository(ClinicRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null.");
        }
        this.repository = repository;
    }

    /** Generates all time slots for a doctor on {@code date} based on working days and hours. */
    public List<LocalTime> generateDailySlots(Doctor doctor, LocalDate date) {
        if (doctor == null || date == null || !doctor.worksOn(date.getDayOfWeek())) {
            return List.of();
        }
        List<LocalTime> slots = new ArrayList<>();
        int cursorMinutes = doctor.getStartHour() * 60;
        int endMinutes = doctor.getEndHour() * 60;
        int step = doctor.getSlotMinutes();

        while (cursorMinutes + step <= endMinutes) {
            slots.add(LocalTime.of(cursorMinutes / 60, cursorMinutes % 60));
            cursorMinutes += step;
        }
        return slots;
    }

    /** Returns currently unbooked time slots for the given doctor and date. */
    public synchronized List<LocalTime> getAvailableSlots(Long doctorId, LocalDate date) {
        Doctor doctor = repository.findDoctorById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + doctorId));
        List<LocalTime> allSlots = generateDailySlots(doctor, date);
        if (allSlots.isEmpty()) {
            return List.of();
        }
        Set<LocalTime> bookedSlots = new HashSet<>();
        for (Appointment appt : repository.findAppointmentsByDoctorAndDate(doctorId, date)) {
            if (appt.getStatus() != AppointmentStatus.CANCELLED) {
                bookedSlots.add(appt.getTimeSlot());
            }
        }
        return allSlots.stream().filter(slot -> !bookedSlots.contains(slot)).toList();
    }

    /** Verifies patient, doctor, schedule, and free slot before booking atomically. */
    public synchronized Appointment bookAppointment(
            Long patientId,
            Long doctorId,
            LocalDate date,
            LocalTime timeSlot,
            String reason
    ) {
        repository.findPatientById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + patientId));
        Doctor doctor = repository.findDoctorById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + doctorId));

        if (!generateDailySlots(doctor, date).contains(timeSlot)) {
            throw new IllegalArgumentException("Slot " + timeSlot + " is outside "
                    + doctor.getFullName() + "'s schedule on " + date.getDayOfWeek() + ".");
        }

        Appointment request = new Appointment(
                null, patientId, doctorId, date, timeSlot, AppointmentStatus.SCHEDULED, reason, "");
        return repository.bookAppointmentAtomically(request);
    }

    public synchronized Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        Appointment existing = requireScheduledAppointment(appointmentId, "reschedule");
        Doctor doctor = repository.findDoctorById(existing.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + existing.getDoctorId()));

        if (!generateDailySlots(doctor, newDate).contains(newTimeSlot)) {
            throw new IllegalArgumentException("Slot " + newTimeSlot + " is outside doctor's schedule on " + newDate.getDayOfWeek() + ".");
        }
        return repository.rescheduleAppointment(appointmentId, newDate, newTimeSlot);
    }

    public synchronized void completeAppointment(Long appointmentId, String notes) {
        requireScheduledAppointment(appointmentId, "complete");
        repository.updateAppointmentStatus(appointmentId, AppointmentStatus.COMPLETED, notes);
    }

    public synchronized void cancelAppointment(Long appointmentId) {
        requireScheduledAppointment(appointmentId, "cancel");
        repository.updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELLED, null);
    }

    public synchronized List<Appointment> getAllAppointments() {
        return repository.findAllAppointments();
    }

    public synchronized Optional<Appointment> getAppointmentById(Long id) {
        return repository.findAppointmentById(id);
    }

    private Appointment requireScheduledAppointment(Long appointmentId, String action) {
        Appointment existing = repository.findAppointmentById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));
        if (existing.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException("Cannot " + action + " appointment #" + appointmentId
                    + " because its status is " + existing.getStatus().getDisplayName() + ".");
        }
        return existing;
    }
}
