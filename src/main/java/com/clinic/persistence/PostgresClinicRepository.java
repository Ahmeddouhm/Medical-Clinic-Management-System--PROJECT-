package com.clinic.persistence;

import com.clinic.factory.DoctorFactory;
import com.clinic.factory.MedicalRecordFactory;
import com.clinic.factory.MedicalRecordRequest;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.LabResultRecord;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.Patient;
import com.clinic.model.PatientHistoryRecord;
import com.clinic.model.PrescriptionRecord;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL JDBC implementation of {@link ClinicRepository}.
 * Uses standard JDBC Connection, PreparedStatement, and ResultSet.
 */
public class PostgresClinicRepository implements ClinicRepository {

    private final String connectionUrl;

    public PostgresClinicRepository() {
        this.connectionUrl = DatabaseConnection.CONNECTION_STRING;
    }

    public PostgresClinicRepository(String connectionUrl) {
        this.connectionUrl = connectionUrl;
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(connectionUrl);
    }

    @Override
    public String getStorageLabel() {
        return "PostgreSQL Connected";
    }

    // ==================== PATIENTS ====================

    @Override
    public List<Patient> findAllPatients() {
        String sql = "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies "
                + "FROM patients ORDER BY id";
        List<Patient> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readPatient(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load patients: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Patient> findPatientById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies "
                + "FROM patients WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(readPatient(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load patient: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Patient> searchPatients(String query) {
        if (query == null || query.isBlank()) {
            return findAllPatients();
        }
        String pattern = "%" + query.trim() + "%";
        String sql = "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies "
                + "FROM patients WHERE full_name ILIKE ? OR phone ILIKE ? OR COALESCE(email, '') ILIKE ? ORDER BY id";
        List<Patient> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readPatient(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not search patients: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Patient savePatient(Patient patient) {
        String sql = "INSERT INTO patients (full_name, date_of_birth, gender, phone, email, address, blood_type, allergies) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setPatientParameters(ps, patient);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    patient.setId(rs.getLong(1));
                }
            }
            return patient;
        } catch (SQLException e) {
            throw new RuntimeException("Could not save patient: " + e.getMessage(), e);
        }
    }

    @Override
    public Patient updatePatient(Patient patient) {
        if (patient == null || patient.getId() == null) {
            throw new IllegalArgumentException("Patient ID is required for update.");
        }
        String sql = "UPDATE patients SET full_name = ?, date_of_birth = ?, gender = ?, phone = ?, "
                + "email = ?, address = ?, blood_type = ?, allergies = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setPatientParameters(ps, patient);
            ps.setLong(9, patient.getId());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalArgumentException("Patient not found with ID: " + patient.getId());
            }
            return patient;
        } catch (SQLException e) {
            throw new RuntimeException("Could not update patient: " + e.getMessage(), e);
        }
    }

    @Override
    public void deletePatient(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Patient ID is required for deletion.");
        }
        String sql = "DELETE FROM patients WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not delete patient: " + e.getMessage(), e);
        }
    }

    // ==================== DOCTORS ====================

    @Override
    public List<Doctor> findAllDoctors() {
        String sql = "SELECT id, full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes FROM doctors ORDER BY id";
        List<Doctor> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readDoctor(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load doctors: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Doctor> findDoctorById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT id, full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes FROM doctors WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(readDoctor(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load doctor: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization) {
        if (specialization == null) {
            return findAllDoctors();
        }
        String sql = "SELECT id, full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes FROM doctors WHERE specialization = ? ORDER BY id";
        List<Doctor> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, specialization.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readDoctor(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not filter doctors: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Doctor saveDoctor(Doctor doctor) {
        String sql = "INSERT INTO doctors (full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setDoctorParameters(ps, doctor);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    doctor.setId(rs.getLong(1));
                }
            }
            return doctor;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
            }
            throw new RuntimeException("Could not save doctor: " + e.getMessage(), e);
        }
    }

    @Override
    public Doctor updateDoctor(Doctor doctor) {
        if (doctor == null || doctor.getId() == null) {
            throw new IllegalArgumentException("Doctor ID is required for update.");
        }
        String sql = "UPDATE doctors SET full_name = ?, specialization = ?, license_number = ?, phone = ?, "
                + "consultation_fee = ?, working_days = ?, start_hour = ?, end_hour = ?, slot_minutes = ? WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setDoctorParameters(ps, doctor);
            ps.setLong(10, doctor.getId());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalArgumentException("Doctor not found with ID: " + doctor.getId());
            }
            return doctor;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
            }
            throw new RuntimeException("Could not update doctor: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteDoctor(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Doctor ID is required for deletion.");
        }
        String sql = "DELETE FROM doctors WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not delete doctor: " + e.getMessage(), e);
        }
    }

    // ==================== APPOINTMENTS ====================

    @Override
    public List<Appointment> findAllAppointments() {
        String sql = "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes "
                + "FROM appointments ORDER BY appointment_date, time_slot";
        List<Appointment> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readAppointment(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load appointments: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Appointment> findAppointmentById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes "
                + "FROM appointments WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(readAppointment(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load appointment: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date) {
        String sql = "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes "
                + "FROM appointments WHERE doctor_id = ? AND appointment_date = ? ORDER BY time_slot";
        List<Appointment> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readAppointment(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load doctor appointments: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Appointment bookAppointmentAtomically(Appointment appointment) {
        String checkSql = "SELECT 1 FROM appointments WHERE doctor_id = ? AND appointment_date = ? AND time_slot = ? AND status <> 'CANCELLED'";
        String insertSql = "INSERT INTO appointments (patient_id, doctor_id, appointment_date, time_slot, status, reason, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";

        try (Connection conn = openConnection()) {
            // Check if slot is already taken
            try (PreparedStatement check = conn.prepareStatement(checkSql)) {
                check.setLong(1, appointment.getDoctorId());
                check.setDate(2, Date.valueOf(appointment.getAppointmentDate()));
                check.setTime(3, Time.valueOf(appointment.getTimeSlot()));
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        throw new IllegalStateException("Slot " + appointment.getTimeSlot()
                                + " on " + appointment.getAppointmentDate() + " is already booked.");
                    }
                }
            }

            // Insert new appointment
            try (PreparedStatement insert = conn.prepareStatement(insertSql)) {
                insert.setLong(1, appointment.getPatientId());
                insert.setLong(2, appointment.getDoctorId());
                insert.setDate(3, Date.valueOf(appointment.getAppointmentDate()));
                insert.setTime(4, Time.valueOf(appointment.getTimeSlot()));
                insert.setString(5, appointment.getStatus().name());
                insert.setString(6, appointment.getReason());
                insert.setString(7, appointment.getNotes());
                try (ResultSet rs = insert.executeQuery()) {
                    if (rs.next()) {
                        appointment.setId(rs.getLong(1));
                    }
                }
            }
            return appointment;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalStateException("Slot " + appointment.getTimeSlot()
                        + " on " + appointment.getAppointmentDate() + " is already booked.");
            }
            if ("23503".equals(e.getSQLState())) {
                throw new IllegalArgumentException("Referenced patient or doctor does not exist.");
            }
            throw new RuntimeException("Could not book appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateAppointmentStatus(Long appointmentId, AppointmentStatus status, String notes) {
        String sql = notes == null
                ? "UPDATE appointments SET status = ? WHERE id = ?"
                : "UPDATE appointments SET status = ?, notes = ? WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (notes == null) {
                ps.setLong(2, appointmentId);
            } else {
                ps.setString(2, notes);
                ps.setLong(3, appointmentId);
            }
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalStateException("Cannot reactivate appointment because the slot is already booked.");
            }
            throw new RuntimeException("Could not update appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        String sql = "UPDATE appointments SET appointment_date = ?, time_slot = ?, status = 'SCHEDULED' "
                + "WHERE id = ? RETURNING id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(newDate));
            ps.setTime(2, Time.valueOf(newTimeSlot));
            ps.setLong(3, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readAppointment(rs);
                }
            }
            throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalStateException("Target slot " + newTimeSlot + " on " + newDate + " is already booked.");
            }
            throw new RuntimeException("Could not reschedule appointment: " + e.getMessage(), e);
        }
    }

    // ==================== MEDICAL RECORDS ====================

    @Override
    public List<MedicalRecord> findAllMedicalRecords() {
        String sql = "SELECT id, patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal "
                + "FROM medical_records ORDER BY record_date DESC, id DESC";
        List<MedicalRecord> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readMedicalRecord(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load medical records: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public List<MedicalRecord> findMedicalRecordsByPatient(Long patientId) {
        String sql = "SELECT id, patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal "
                + "FROM medical_records WHERE patient_id = ? ORDER BY record_date DESC, id DESC";
        List<MedicalRecord> list = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readMedicalRecord(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load patient medical records: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public MedicalRecord saveMedicalRecord(MedicalRecord record) {
        String sql = "INSERT INTO medical_records (patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setMedicalRecordParameters(ps, record);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    record.setId(rs.getLong(1));
                }
            }
            return record;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new IllegalArgumentException("Referenced patient or doctor does not exist.");
            }
            throw new RuntimeException("Could not save medical record: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteMedicalRecord(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Medical record ID is required for deletion.");
        }
        String sql = "DELETE FROM medical_records WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not delete medical record: " + e.getMessage(), e);
        }
    }

    // ==================== ROW MAPPING HELPERS ====================

    private void setPatientParameters(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1, p.getFullName());
        ps.setDate(2, Date.valueOf(p.getDateOfBirth()));
        ps.setString(3, p.getGender());
        ps.setString(4, p.getPhone());
        ps.setString(5, p.getEmail());
        ps.setString(6, p.getAddress());
        ps.setString(7, p.getBloodType());
        ps.setString(8, p.getAllergies());
    }

    private void setDoctorParameters(PreparedStatement ps, Doctor d) throws SQLException {
        ps.setString(1, d.getFullName());
        ps.setString(2, d.getSpecialization().name());
        ps.setString(3, d.getLicenseNumber());
        ps.setString(4, d.getPhone());
        ps.setBigDecimal(5, d.getConsultationFee());
        ps.setString(6, d.serializeWorkingDays());
        ps.setInt(7, d.getStartHour());
        ps.setInt(8, d.getEndHour());
        ps.setInt(9, d.getSlotMinutes());
    }

    private void setMedicalRecordParameters(PreparedStatement ps, MedicalRecord record) throws SQLException {
        ps.setLong(1, record.getPatientId());
        if (record.getDoctorId() == null) {
            ps.setNull(2, Types.BIGINT);
        } else {
            ps.setLong(2, record.getDoctorId());
        }
        ps.setString(3, record.getRecordType().name());
        ps.setString(4, record.getTitle());
        ps.setDate(5, Date.valueOf(record.getRecordDate()));
        ps.setString(6, record.getSummary());

        // Default unused subtype columns to NULL
        for (int i = 7; i <= 18; i++) {
            ps.setNull(i, i == 13 ? Types.INTEGER : Types.VARCHAR);
        }
        ps.setBoolean(19, false);

        if (record instanceof PatientHistoryRecord) {
            PatientHistoryRecord history = (PatientHistoryRecord) record;
            ps.setString(7, history.getDiagnosis());
            ps.setString(8, history.getPastConditions());
            ps.setString(9, history.getFamilyHistory());
        } else if (record instanceof PrescriptionRecord) {
            PrescriptionRecord rx = (PrescriptionRecord) record;
            ps.setString(10, rx.getMedicationName());
            ps.setString(11, rx.getDosage());
            ps.setString(12, rx.getFrequency());
            ps.setInt(13, rx.getDurationDays());
            ps.setString(14, rx.getInstructions());
        } else if (record instanceof LabResultRecord) {
            LabResultRecord lab = (LabResultRecord) record;
            ps.setString(15, lab.getTestName());
            ps.setString(16, lab.getTestValue());
            ps.setString(17, lab.getUnit());
            ps.setString(18, lab.getReferenceRange());
            ps.setBoolean(19, lab.isAbnormal());
        }
    }

    private Patient readPatient(ResultSet rs) throws SQLException {
        return new Patient(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getDate("date_of_birth").toLocalDate(),
                rs.getString("gender"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("address"),
                rs.getString("blood_type"),
                rs.getString("allergies")
        );
    }

    private Doctor readDoctor(ResultSet rs) throws SQLException {
        DoctorSpecialization spec = DoctorSpecialization.fromString(rs.getString("specialization"));
        return DoctorFactory.createDoctor(
                spec,
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("license_number"),
                rs.getString("phone"),
                rs.getBigDecimal("consultation_fee"),
                Doctor.parseWorkingDays(rs.getString("working_days")),
                rs.getInt("start_hour"),
                rs.getInt("end_hour"),
                rs.getInt("slot_minutes")
        );
    }

    private Appointment readAppointment(ResultSet rs) throws SQLException {
        return new Appointment(
                rs.getLong("id"),
                rs.getLong("patient_id"),
                rs.getLong("doctor_id"),
                rs.getDate("appointment_date").toLocalDate(),
                rs.getTime("time_slot").toLocalTime(),
                AppointmentStatus.fromString(rs.getString("status")),
                rs.getString("reason"),
                rs.getString("notes")
        );
    }

    private MedicalRecord readMedicalRecord(ResultSet rs) throws SQLException {
        long doctorVal = rs.getLong("doctor_id");
        Long doctorId = rs.wasNull() ? null : doctorVal;

        MedicalRecordRequest request = new MedicalRecordRequest()
                .id(rs.getLong("id"))
                .patientId(rs.getLong("patient_id"))
                .doctorId(doctorId)
                .recordType(MedicalRecordType.fromString(rs.getString("record_type")))
                .title(rs.getString("title"))
                .recordDate(rs.getDate("record_date").toLocalDate())
                .summary(rs.getString("summary"))
                .diagnosis(rs.getString("diagnosis"))
                .pastConditions(rs.getString("past_conditions"))
                .familyHistory(rs.getString("family_history"))
                .medicationName(rs.getString("medication_name"))
                .dosage(rs.getString("dosage"))
                .frequency(rs.getString("frequency"))
                .durationDays(rs.getInt("duration_days"))
                .instructions(rs.getString("instructions"))
                .testName(rs.getString("test_name"))
                .testValue(rs.getString("test_value"))
                .unit(rs.getString("unit"))
                .referenceRange(rs.getString("reference_range"))
                .abnormal(rs.getBoolean("is_abnormal"));

        return MedicalRecordFactory.createRecord(request);
    }
}
