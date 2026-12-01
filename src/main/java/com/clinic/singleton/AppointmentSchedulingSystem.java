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
 * Singleton Pattern: Coordinates doctor schedule generation, slot availability checks,
 * and synchronized appointment booking so slots are checked and assigned consistently.
 */
public final class AppointmentSchedulingSystem {

    private static volatile AppointmentSchedulingSystem instance;

    private final Object schedulingLock = new Object();
    private volatile ClinicRepository repository;

    private AppointmentSchedulingSystem() {
        this.repository = new InMemoryClinicRepository();
    }

    /**
     * Returns the single global {@link AppointmentSchedulingSystem} instance.
     */
    public static AppointmentSchedulingSystem getInstance() {
        AppointmentSchedulingSystem current = instance;
        if (current == null) {
            synchronized (AppointmentSchedulingSystem.class) {
                current = instance;
                if (current == null) {
                    current = new AppointmentSchedulingSystem();
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Binds the active persistence repository (e.g., PostgreSQL or In-Memory).
     */
    public void setRepository(ClinicRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null.");
        }
        synchronized (schedulingLock) {
            this.repository = repository;
        }
    }

    /**
     * Generates all potential time slots for a doctor on a given date based on working days and hours.
     */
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

    /**
     * Returns all currently unbooked slots for the given doctor on the requested date.
     */
    public List<LocalTime> getAvailableSlots(Long doctorId, LocalDate date) {
        synchronized (schedulingLock) {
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
            return allSlots.stream()
                    .filter(slot -> !bookedSlots.contains(slot))
                    .toList();
        }
    }

    /**
     * Atomically verifies patient, doctor, schedule validity, and slot availability before booking.
     */
    public Appointment bookAppointment(
            Long patientId,
            Long doctorId,
            LocalDate date,
            LocalTime timeSlot,
            String reason
    ) {
        synchronized (schedulingLock) {
            repository.findPatientById(patientId)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + patientId));
            Doctor doctor = repository.findDoctorById(doctorId)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + doctorId));

            List<LocalTime> validSlots = generateDailySlots(doctor, date);
            if (!validSlots.contains(timeSlot)) {
                throw new IllegalArgumentException("Slot " + timeSlot + " is outside "
                        + doctor.getFullName() + "'s schedule on " + date.getDayOfWeek() + ".");
            }

            Appointment request = new Appointment(
                    null,
                    patientId,
                    doctorId,
                    date,
                    timeSlot,
                    AppointmentStatus.SCHEDULED,
                    reason,
                    ""
            );
            return repository.bookAppointmentAtomically(request);
        }
    }

    public Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        synchronized (schedulingLock) {
            Appointment existing = requireScheduledAppointment(appointmentId, "reschedule");
            Doctor doctor = repository.findDoctorById(existing.getDoctorId())
                    .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + existing.getDoctorId()));

            List<LocalTime> validSlots = generateDailySlots(doctor, newDate);
            if (!validSlots.contains(newTimeSlot)) {
                throw new IllegalArgumentException("Slot " + newTimeSlot + " is outside doctor's schedule on " + newDate.getDayOfWeek() + ".");
            }
            return repository.rescheduleAppointment(appointmentId, newDate, newTimeSlot);
        }
    }

    public void completeAppointment(Long appointmentId, String notes) {
        synchronized (schedulingLock) {
            requireScheduledAppointment(appointmentId, "complete");
            repository.updateAppointmentStatus(appointmentId, AppointmentStatus.COMPLETED, notes);
        }
    }

    public void cancelAppointment(Long appointmentId) {
        synchronized (schedulingLock) {
            requireScheduledAppointment(appointmentId, "cancel");
            repository.updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELLED, null);
        }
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

    public List<Appointment> getAllAppointments() {
        synchronized (schedulingLock) {
            return repository.findAllAppointments();
        }
    }

    public Optional<Appointment> getAppointmentById(Long id) {
        synchronized (schedulingLock) {
            return repository.findAppointmentById(id);
        }
    }
}

