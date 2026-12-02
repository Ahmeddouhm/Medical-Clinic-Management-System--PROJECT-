package com.clinic.singleton;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.persistence.AppointmentRepository;
import com.clinic.persistence.ClinicRepository;
import com.clinic.persistence.DoctorRepository;
import com.clinic.persistence.InMemoryClinicRepository;
import com.clinic.persistence.PatientRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Singleton Pattern + DIP + ISP: checks doctor availability and books appointments consistently
 * using segregated {@link PatientRepository}, {@link DoctorRepository}, and {@link AppointmentRepository} abstractions.
 */
public final class AppointmentSchedulingSystem {

    private static AppointmentSchedulingSystem instance;
    private PatientRepository patientRepository;
    private DoctorRepository doctorRepository;
    private AppointmentRepository appointmentRepository;

    private AppointmentSchedulingSystem() {
        InMemoryClinicRepository defaults = new InMemoryClinicRepository();
        this.patientRepository = defaults;
        this.doctorRepository = defaults;
        this.appointmentRepository = defaults;
    }

    /** Returns the single shared {@link AppointmentSchedulingSystem} instance. */
    public static synchronized AppointmentSchedulingSystem getInstance() {
        if (instance == null) {
            instance = new AppointmentSchedulingSystem();
        }
        return instance;
    }

    public synchronized void setRepository(ClinicRepository repository) {
        setRepositories(repository, repository, repository);
    }

    public synchronized void setRepositories(
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository
    ) {
        if (patientRepository == null || doctorRepository == null || appointmentRepository == null) {
            throw new IllegalArgumentException("Repositories cannot be null.");
        }
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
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
        Doctor doctor = doctorRepository.findDoctorById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + doctorId));
        List<LocalTime> allSlots = generateDailySlots(doctor, date);
        if (allSlots.isEmpty()) {
            return List.of();
        }
        Set<LocalTime> bookedSlots = new HashSet<>();
        for (Appointment appt : appointmentRepository.findAppointmentsByDoctorAndDate(doctorId, date)) {
            if (appt.getStatus() != AppointmentStatus.CANCELLED) {
                bookedSlots.add(appt.getTimeSlot());
            }
        }
        List<LocalTime> freeSlots = new ArrayList<>();
        for (LocalTime slot : allSlots) {
            if (!bookedSlots.contains(slot)) {
                freeSlots.add(slot);
            }
        }
        return freeSlots;
    }

    /** Verifies patient, doctor, schedule, and free slot before booking atomically. */
    public synchronized Appointment bookAppointment(
            Long patientId,
            Long doctorId,
            LocalDate date,
            LocalTime timeSlot,
            String reason
    ) {
        patientRepository.findPatientById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + patientId));
        Doctor doctor = doctorRepository.findDoctorById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + doctorId));

        if (!generateDailySlots(doctor, date).contains(timeSlot)) {
            throw new IllegalArgumentException("Slot " + timeSlot + " is outside "
                    + doctor.getFullName() + "'s schedule on " + date.getDayOfWeek() + ".");
        }

        Appointment request = new Appointment(
                null, patientId, doctorId, date, timeSlot, AppointmentStatus.SCHEDULED, reason, "");
        return appointmentRepository.bookAppointmentAtomically(request);
    }

    public synchronized Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        Appointment existing = requireScheduledAppointment(appointmentId, "reschedule");
        Doctor doctor = doctorRepository.findDoctorById(existing.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found with ID: " + existing.getDoctorId()));

        if (!generateDailySlots(doctor, newDate).contains(newTimeSlot)) {
            throw new IllegalArgumentException("Slot " + newTimeSlot + " is outside doctor's schedule on " + newDate.getDayOfWeek() + ".");
        }
        return appointmentRepository.rescheduleAppointment(appointmentId, newDate, newTimeSlot);
    }

    public synchronized void completeAppointment(Long appointmentId, String notes) {
        requireScheduledAppointment(appointmentId, "complete");
        appointmentRepository.updateAppointmentStatus(appointmentId, AppointmentStatus.COMPLETED, notes);
    }

    public synchronized void cancelAppointment(Long appointmentId) {
        requireScheduledAppointment(appointmentId, "cancel");
        appointmentRepository.updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELLED, null);
    }

    public synchronized List<Appointment> getAllAppointments() {
        return appointmentRepository.findAllAppointments();
    }

    public synchronized Optional<Appointment> getAppointmentById(Long id) {
        return appointmentRepository.findAppointmentById(id);
    }

    private Appointment requireScheduledAppointment(Long appointmentId, String action) {
        Appointment existing = appointmentRepository.findAppointmentById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));
        if (existing.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException("Cannot " + action + " appointment #" + appointmentId
                    + " because its status is " + existing.getStatus().getDisplayName() + ".");
        }
        return existing;
    }
}
