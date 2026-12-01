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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe in-memory {@link ClinicRepository} used for tests and offline preview mode.
 */
public class InMemoryClinicRepository implements ClinicRepository {

    private final AtomicLong patientSeq = new AtomicLong(1);
    private final AtomicLong doctorSeq = new AtomicLong(1);
    private final AtomicLong appointmentSeq = new AtomicLong(1);
    private final AtomicLong recordSeq = new AtomicLong(1);

    private final Map<Long, Patient> patients = new ConcurrentHashMap<>();
    private final Map<Long, Doctor> doctors = new ConcurrentHashMap<>();
    private final Map<Long, Appointment> appointments = new ConcurrentHashMap<>();
    private final Map<Long, MedicalRecord> medicalRecords = new ConcurrentHashMap<>();

    @Override
    public String getStorageLabel() {
        return "In-Memory Mode";
    }

    @Override
    public List<Patient> findAllPatients() {
        return patients.values().stream()
                .sorted(Comparator.comparing(Patient::getId))
                .toList();
    }

    @Override
    public Optional<Patient> findPatientById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(patients.get(id));
    }

    @Override
    public List<Patient> searchPatients(String query) {
        if (query == null || query.isBlank()) {
            return findAllPatients();
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return patients.values().stream()
                .filter(p -> p.getFullName().toLowerCase(Locale.ROOT).contains(needle)
                        || p.getPhone().toLowerCase(Locale.ROOT).contains(needle)
                        || p.getEmail().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(Patient::getId))
                .toList();
    }

    @Override
    public Patient savePatient(Patient patient) {
        long id = patient.getId() != null ? patient.getId() : patientSeq.getAndIncrement();
        patientSeq.accumulateAndGet(id + 1, Math::max);
        Patient stored = copyPatient(id, patient);
        patients.put(id, stored);
        return stored;
    }

    @Override
    public Patient updatePatient(Patient patient) {
        if (patient.getId() == null || !patients.containsKey(patient.getId())) {
            throw new IllegalArgumentException("Patient not found with ID: " + patient.getId());
        }
        Patient stored = copyPatient(patient.getId(), patient);
        patients.put(patient.getId(), stored);
        return stored;
    }

    @Override
    public void deletePatient(Long id) {
        patients.remove(id);
        appointments.values().removeIf(a -> a.getPatientId().equals(id));
        medicalRecords.values().removeIf(r -> r.getPatientId().equals(id));
    }

    @Override
    public List<Doctor> findAllDoctors() {
        return doctors.values().stream()
                .sorted(Comparator.comparing(Doctor::getId))
                .toList();
    }

    @Override
    public Optional<Doctor> findDoctorById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(doctors.get(id));
    }

    @Override
    public List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization) {
        if (specialization == null) {
            return findAllDoctors();
        }
        return doctors.values().stream()
                .filter(d -> d.getSpecialization() == specialization)
                .sorted(Comparator.comparing(Doctor::getId))
                .toList();
    }

    @Override
    public synchronized Doctor saveDoctor(Doctor doctor) {
        boolean duplicateLicense = doctors.values().stream()
                .anyMatch(d -> d.getLicenseNumber().equalsIgnoreCase(doctor.getLicenseNumber()));
        if (duplicateLicense) {
            throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
        }
        long id = doctor.getId() != null ? doctor.getId() : doctorSeq.getAndIncrement();
        doctorSeq.accumulateAndGet(id + 1, Math::max);
        Doctor stored = copyDoctor(id, doctor);
        doctors.put(id, stored);
        return stored;
    }

    @Override
    public synchronized Doctor updateDoctor(Doctor doctor) {
        if (doctor.getId() == null || !doctors.containsKey(doctor.getId())) {
            throw new IllegalArgumentException("Doctor not found with ID: " + doctor.getId());
        }
        boolean duplicateLicense = doctors.values().stream()
                .anyMatch(d -> !d.getId().equals(doctor.getId())
                        && d.getLicenseNumber().equalsIgnoreCase(doctor.getLicenseNumber()));
        if (duplicateLicense) {
            throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
        }
        Doctor stored = copyDoctor(doctor.getId(), doctor);
        doctors.put(doctor.getId(), stored);
        return stored;
    }

    @Override
    public void deleteDoctor(Long id) {
        doctors.remove(id);
        appointments.values().removeIf(a -> a.getDoctorId().equals(id));
    }

    @Override
    public List<Appointment> findAllAppointments() {
        return appointments.values().stream()
                .sorted(Comparator.comparing(Appointment::getAppointmentDate)
                        .thenComparing(Appointment::getTimeSlot))
                .toList();
    }

    @Override
    public Optional<Appointment> findAppointmentById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(appointments.get(id));
    }

    @Override
    public List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date) {
        return appointments.values().stream()
                .filter(a -> a.getDoctorId().equals(doctorId) && a.getAppointmentDate().equals(date))
                .sorted(Comparator.comparing(Appointment::getTimeSlot))
                .toList();
    }

    @Override
    public synchronized Appointment bookAppointmentAtomically(Appointment appointment) {
        boolean slotTaken = appointments.values().stream()
                .anyMatch(existing -> existing.getDoctorId().equals(appointment.getDoctorId())
                        && existing.getAppointmentDate().equals(appointment.getAppointmentDate())
                        && existing.getTimeSlot().equals(appointment.getTimeSlot())
                        && existing.getStatus() != AppointmentStatus.CANCELLED);
        if (slotTaken) {
            throw new IllegalStateException("Slot " + appointment.getTimeSlot()
                    + " on " + appointment.getAppointmentDate() + " is already booked.");
        }
        long id = appointmentSeq.getAndIncrement();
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
        boolean slotTaken = appointments.values().stream()
                .anyMatch(other -> !other.getId().equals(appointmentId)
                        && other.getDoctorId().equals(existing.getDoctorId())
                        && other.getAppointmentDate().equals(newDate)
                        && other.getTimeSlot().equals(newTimeSlot)
                        && other.getStatus() != AppointmentStatus.CANCELLED);
        if (slotTaken) {
            throw new IllegalStateException("Target slot " + newTimeSlot + " on " + newDate + " is already booked.");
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
    public List<MedicalRecord> findAllMedicalRecords() {
        return medicalRecords.values().stream()
                .sorted(Comparator.comparing(MedicalRecord::getRecordDate).reversed()
                        .thenComparing(MedicalRecord::getId, Comparator.reverseOrder()))
                .toList();
    }

    @Override
    public List<MedicalRecord> findMedicalRecordsByPatient(Long patientId) {
        List<MedicalRecord> result = new ArrayList<>();
        for (MedicalRecord r : findAllMedicalRecords()) {
            if (r.getPatientId().equals(patientId)) {
                result.add(r);
            }
        }
        return result;
    }

    @Override
    public MedicalRecord saveMedicalRecord(MedicalRecord record) {
        long id = record.getId() != null ? record.getId() : recordSeq.getAndIncrement();
        record.setId(id);
        medicalRecords.put(id, record);
        return record;
    }

    @Override
    public void deleteMedicalRecord(Long id) {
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

