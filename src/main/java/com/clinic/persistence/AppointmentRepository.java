package com.clinic.persistence;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Interface Segregation Principle (ISP): focused contract for appointment persistence only.
 */
public interface AppointmentRepository {

    List<Appointment> findAllAppointments();

    Optional<Appointment> findAppointmentById(Long id);

    List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date);

    Appointment bookAppointmentAtomically(Appointment appointment);

    void updateAppointmentStatus(Long appointmentId, AppointmentStatus status, String notes);

    Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot);
}

