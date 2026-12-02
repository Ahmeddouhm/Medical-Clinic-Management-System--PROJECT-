package com.clinic.persistence;

import com.clinic.factory.DoctorFactory;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.MedicalRecord;
import com.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Simple in-memory {@link ClinicRepository} backed by HashMaps (used for unit tests).
 */
public class InMemoryClinicRepository implements ClinicRepository {

    private long nextPatientId = 1;
    private long nextDoctorId = 1;
    private long nextAppointmentId = 1;
    private long nextRecordId = 1;

    private final Map<Long, Patient> patients = new HashMap<>();
    private final Map<Long, Doctor> doctors = new HashMap<>();
    private final Map<Long, Appointment> appointments = new HashMap<>();
    private final Map<Long, MedicalRecord> medicalRecords = new HashMap<>();

    @Override
    public String getStorageLabel() {
        return "In-Memory Mode";
    }

    @Override
    public synchronized List<Patient> findAllPatients() {
        List<Patient> list = new ArrayList<>(patients.values());
        list.sort(Comparator.comparing(Patient::getId));
        return list;
    }

    @Override
    public synchronized Optional<Patient> findPatientById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(patients.get(id));
    }

    @Override
    public synchronized List<Patient> searchPatients(String query) {
        if (query == null || query.isBlank()) {
            return findAllPatients();
        }
        String needle = query.trim().toLowerCase();
        List<Patient> result = new ArrayList<>();
        for (Patient p : findAllPatients()) {
            if (p.getFullName().toLowerCase().contains(needle)
                    || p.getPhone().toLowerCase().contains(needle)
                    || p.getEmail().toLowerCase().contains(needle)) {
                result.add(p);
            }
        }
        return result;
    }

    @Override
    public synchronized Patient savePatient(Patient patient) {
        long id = patient.getId() != null ? patient.getId() : nextPatientId++;
        if (id >= nextPatientId) {
            nextPatientId = id + 1;
        }
        Patient copy = copyPatient(id, patient);
        patients.put(id, copy);
        return copy;
    }

    @Override
    public synchronized Patient updatePatient(Patient patient) {
        if (patient.getId() == null || !patients.containsKey(patient.getId())) {
            throw new IllegalArgumentException("Patient not found with ID: " + patient.getId());
        }
        Patient copy = copyPatient(patient.getId(), patient);
        patients.put(patient.getId(), copy);
        return copy;
    }

    @Override
    public synchronized void deletePatient(Long id) {
        patients.remove(id);
        Iterator<Appointment> apptIt = appointments.values().iterator();
        while (apptIt.hasNext()) {
            if (apptIt.next().getPatientId().equals(id)) {
                apptIt.remove();
            }
        }
        Iterator<MedicalRecord> recIt = medicalRecords.values().iterator();
        while (recIt.hasNext()) {
            if (recIt.next().getPatientId().equals(id)) {
                recIt.remove();
            }
        }
    }

    @Override
    public synchronized List<Doctor> findAllDoctors() {
        List<Doctor> list = new ArrayList<>(doctors.values());
        list.sort(Comparator.comparing(Doctor::getId));
        return list;
    }

    @Override
    public synchronized Optional<Doctor> findDoctorById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(doctors.get(id));
    }

    @Override
    public synchronized List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization) {
        if (specialization == null) {
            return findAllDoctors();
        }
        List<Doctor> result = new ArrayList<>();
        for (Doctor d : findAllDoctors()) {
            if (d.getSpecialization() == specialization) {
                result.add(d);
            }
        }
        return result;
    }

    @Override
    public synchronized Doctor saveDoctor(Doctor doctor) {
        for (Doctor existing : doctors.values()) {
            if (existing.getLicenseNumber().equalsIgnoreCase(doctor.getLicenseNumber())) {
                throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
            }
        }
        long id = doctor.getId() != null ? doctor.getId() : nextDoctorId++;
        if (id >= nextDoctorId) {
            nextDoctorId = id + 1;
        }
        Doctor copy = copyDoctor(id, doctor);
        doctors.put(id, copy);
        return copy;
    }

    @Override
    public synchronized Doctor updateDoctor(Doctor doctor) {
        if (doctor.getId() == null || !doctors.containsKey(doctor.getId())) {
            throw new IllegalArgumentException("Doctor not found with ID: " + doctor.getId());
        }
        for (Doctor existing : doctors.values()) {
            if (!existing.getId().equals(doctor.getId())
                    && existing.getLicenseNumber().equalsIgnoreCase(doctor.getLicenseNumber())) {
                throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
            }
        }
        Doctor copy = copyDoctor(doctor.getId(), doctor);
        doctors.put(doctor.getId(), copy);
        return copy;
    }

    @Override
    public synchronized void deleteDoctor(Long id) {
        doctors.remove(id);
        Iterator<Appointment> it = appointments.values().iterator();
        while (it.hasNext()) {
            if (it.next().getDoctorId().equals(id)) {
                it.remove();
            }
        }
    }

    @Override
    public synchronized List<Appointment> findAllAppointments() {
        List<Appointment> list = new ArrayList<>(appointments.values());
        list.sort(Comparator.comparing(Appointment::getAppointmentDate).thenComparing(Appointment::getTimeSlot));
        return list;
    }

    @Override
    public synchronized Optional<Appointment> findAppointmentById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(appointments.get(id));
    }

    @Override
    public synchronized List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : findAllAppointments()) {
            if (a.getDoctorId().equals(doctorId) && a.getAppointmentDate().equals(date)) {
                result.add(a);
            }
        }
        return result;
    }

    @Override
    public synchronized Appointment bookAppointmentAtomically(Appointment appointment) {
        for (Appointment existing : appointments.values()) {
            if (existing.getDoctorId().equals(appointment.getDoctorId())
                    && existing.getAppointmentDate().equals(appointment.getAppointmentDate())
                    && existing.getTimeSlot().equals(appointment.getTimeSlot())
                    && existing.getStatus() != AppointmentStatus.CANCELLED) {
                throw new IllegalStateException("Slot " + appointment.getTimeSlot()
                        + " on " + appointment.getAppointmentDate() + " is already booked.");
            }
        }
        long id = nextAppointmentId++;
        Appointment stored = new Appointment(
                id,
                appointment.getPatientId(),
                appointment.getDoctorId(),
                appointment.getAppointmentDate(),
                appointment.getTimeSlot(),
                appointment.getStatus(),
                appointment.getReason(),
                appointment.getNotes()
        );
        appointments.put(id, stored);
        return stored;
    }

    @Override
    public synchronized void updateAppointmentStatus(Long appointmentId, AppointmentStatus status, String notes) {
        Appointment existing = appointments.get(appointmentId);
        if (existing == null) {
            throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
        }
        existing.setStatus(status);
        if (notes != null) {
            existing.setNotes(notes);
        }
    }

    @Override
    public synchronized Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        Appointment existing = appointments.get(appointmentId);
        if (existing == null) {
            throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
        }
        for (Appointment other : appointments.values()) {
            if (!other.getId().equals(appointmentId)
                    && other.getDoctorId().equals(existing.getDoctorId())
                    && other.getAppointmentDate().equals(newDate)
                    && other.getTimeSlot().equals(newTimeSlot)
                    && other.getStatus() != AppointmentStatus.CANCELLED) {
                throw new IllegalStateException("Target slot " + newTimeSlot + " on " + newDate + " is already booked.");
            }
        }
        Appointment updated = new Appointment(
                existing.getId(),
                existing.getPatientId(),
                existing.getDoctorId(),
                newDate,
                newTimeSlot,
                AppointmentStatus.SCHEDULED,
                existing.getReason(),
                existing.getNotes()
        );
        appointments.put(appointmentId, updated);
        return updated;
    }

    @Override
    public synchronized List<MedicalRecord> findAllMedicalRecords() {
        List<MedicalRecord> list = new ArrayList<>(medicalRecords.values());
        list.sort(Comparator.comparing(MedicalRecord::getRecordDate).reversed()
                .thenComparing(MedicalRecord::getId, Comparator.reverseOrder()));
        return list;
    }

    @Override
    public synchronized List<MedicalRecord> findMedicalRecordsByPatient(Long patientId) {
        List<MedicalRecord> result = new ArrayList<>();
        for (MedicalRecord r : findAllMedicalRecords()) {
            if (r.getPatientId().equals(patientId)) {
                result.add(r);
            }
        }
        return result;
    }

    @Override
    public synchronized MedicalRecord saveMedicalRecord(MedicalRecord record) {
        long id = record.getId() != null ? record.getId() : nextRecordId++;
        if (id >= nextRecordId) {
            nextRecordId = id + 1;
        }
        record.setId(id);
        medicalRecords.put(id, record);
        return record;
    }

    @Override
    public synchronized void deleteMedicalRecord(Long id) {
        medicalRecords.remove(id);
    }

    private Patient copyPatient(Long id, Patient source) {
        return new Patient(
                id,
                source.getFullName(),
                source.getDateOfBirth(),
                source.getGender(),
                source.getPhone(),
                source.getEmail(),
                source.getAddress(),
                source.getBloodType(),
                source.getAllergies()
        );
    }

    private Doctor copyDoctor(Long id, Doctor source) {
        return DoctorFactory.createDoctor(
                source.getSpecialization(),
                id,
                source.getFullName(),
                source.getLicenseNumber(),
                source.getPhone(),
                source.getConsultationFee(),
                source.getWorkingDays(),
                source.getStartHour(),
                source.getEndHour(),
                source.getSlotMinutes()
        );
    }
}
