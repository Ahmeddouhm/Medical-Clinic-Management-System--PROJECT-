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
 * Uses {@link DoctorFactory} and {@link MedicalRecordFactory} when hydrating rows from SQL.
 */
public class PostgresClinicRepository implements ClinicRepository {

    private static final String UNIQUE_VIOLATION_SQL_STATE = "23505";
    private static final String FK_VIOLATION_SQL_STATE = "23503";

    private final DatabaseConnectionManager connectionManager;

    public PostgresClinicRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public String getStorageLabel() {
        DatabaseConfig cfg = connectionManager.getConfig();
        return "PostgreSQL (" + cfg.getHost() + ":" + cfg.getPort() + "/" + cfg.getDatabaseName() + ")";
    }

    @Override
    public List<Patient> findAllPatients() {
        String sql = "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies "
                + "FROM patients ORDER BY id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Patient> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapPatient(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch patients from PostgreSQL: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Patient> findPatientById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies "
                + "FROM patients WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPatient(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch patient " + id + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Patient> searchPatients(String query) {
        if (query == null || query.isBlank()) {
            return findAllPatients();
        }
        String pattern = "%" + query.trim() + "%";
        String sql = "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies "
                + "FROM patients WHERE full_name ILIKE ? OR phone ILIKE ? OR COALESCE(email, '') ILIKE ? ORDER BY id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                List<Patient> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapPatient(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to search patients: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Patient savePatient(Patient patient) {
        String sql = "INSERT INTO patients (full_name, date_of_birth, gender, phone, email, address, blood_type, allergies) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindPatientParams(ps, patient);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    patient.setId(rs.getLong(1));
                }
                return patient;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to save patient: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Patient updatePatient(Patient patient) {
        if (patient == null || patient.getId() == null) {
            throw new IllegalArgumentException("Patient ID is required for update.");
        }
        String sql = "UPDATE patients SET full_name = ?, date_of_birth = ?, gender = ?, phone = ?, "
                + "email = ?, address = ?, blood_type = ?, allergies = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindPatientParams(ps, patient);
            ps.setLong(9, patient.getId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new IllegalArgumentException("Patient not found with ID: " + patient.getId());
            }
            return patient;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update patient: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deletePatient(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Patient ID is required for deletion.");
        }
        String sql = "DELETE FROM patients WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to delete patient: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Doctor> findAllDoctors() {
        String sql = "SELECT id, full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes FROM doctors ORDER BY id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Doctor> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapDoctor(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch doctors: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Doctor> findDoctorById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT id, full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes FROM doctors WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDoctor(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch doctor " + id + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization) {
        if (specialization == null) {
            return findAllDoctors();
        }
        String sql = "SELECT id, full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes FROM doctors WHERE specialization = ? ORDER BY id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, specialization.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<Doctor> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapDoctor(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to filter doctors: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Doctor saveDoctor(Doctor doctor) {
        String sql = "INSERT INTO doctors (full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindDoctorParams(ps, doctor);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    doctor.setId(rs.getLong(1));
                }
                return doctor;
            }
        } catch (SQLException ex) {
            if (UNIQUE_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
            }
            throw new IllegalStateException("Failed to save doctor: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Doctor updateDoctor(Doctor doctor) {
        if (doctor == null || doctor.getId() == null) {
            throw new IllegalArgumentException("Doctor ID is required for update.");
        }
        String sql = "UPDATE doctors SET full_name = ?, specialization = ?, license_number = ?, phone = ?, "
                + "consultation_fee = ?, working_days = ?, start_hour = ?, end_hour = ?, slot_minutes = ? WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindDoctorParams(ps, doctor);
            ps.setLong(10, doctor.getId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new IllegalArgumentException("Doctor not found with ID: " + doctor.getId());
            }
            return doctor;
        } catch (SQLException ex) {
            if (UNIQUE_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                throw new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
            }
            throw new IllegalStateException("Failed to update doctor: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteDoctor(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Doctor ID is required for deletion.");
        }
        String sql = "DELETE FROM doctors WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to delete doctor: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Appointment> findAllAppointments() {
        String sql = "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes "
                + "FROM appointments ORDER BY appointment_date, time_slot";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Appointment> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapAppointment(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch appointments: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Appointment> findAppointmentById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes "
                + "FROM appointments WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapAppointment(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch appointment " + id + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date) {
        String sql = "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes "
                + "FROM appointments WHERE doctor_id = ? AND appointment_date = ? ORDER BY time_slot";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                List<Appointment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapAppointment(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch doctor appointments: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Appointment bookAppointmentAtomically(Appointment appointment) {
        String checkSql = "SELECT 1 FROM appointments "
                + "WHERE doctor_id = ? AND appointment_date = ? AND time_slot = ? AND status <> 'CANCELLED'";
        String insertSql = "INSERT INTO appointments (patient_id, doctor_id, appointment_date, time_slot, status, reason, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";

        try (Connection conn = connectionManager.openConnection()) {
            conn.setAutoCommit(false);
            try {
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
                conn.commit();
                return appointment;
            } catch (SQLException ex) {
                safeRollback(conn, ex);
                if (UNIQUE_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                    throw new IllegalStateException("Slot " + appointment.getTimeSlot()
                            + " on " + appointment.getAppointmentDate() + " is already booked.");
                }
                if (FK_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                    throw new IllegalArgumentException("Referenced patient or doctor does not exist.");
                }
                throw ex;
            } catch (RuntimeException ex) {
                safeRollback(conn, ex);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Connection is closing via try-with-resources
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to book appointment: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void updateAppointmentStatus(Long appointmentId, AppointmentStatus status, String notes) {
        String sql = notes == null
                ? "UPDATE appointments SET status = ? WHERE id = ?"
                : "UPDATE appointments SET status = ?, notes = ? WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (notes == null) {
                ps.setLong(2, appointmentId);
            } else {
                ps.setString(2, notes);
                ps.setLong(3, appointmentId);
            }
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
            }
        } catch (SQLException ex) {
            if (UNIQUE_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                throw new IllegalStateException("Cannot reactivate appointment because the slot is already booked.");
            }
            throw new IllegalStateException("Failed to update appointment status: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        String sql = "UPDATE appointments SET appointment_date = ?, time_slot = ?, status = 'SCHEDULED' "
                + "WHERE id = ? RETURNING id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(newDate));
            ps.setTime(2, Time.valueOf(newTimeSlot));
            ps.setLong(3, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
                }
                return mapAppointment(rs);
            }
        } catch (SQLException ex) {
            if (UNIQUE_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                throw new IllegalStateException("Target slot " + newTimeSlot + " on " + newDate + " is already booked.");
            }
            throw new IllegalStateException("Failed to reschedule appointment: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<MedicalRecord> findAllMedicalRecords() {
        String sql = "SELECT id, patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal "
                + "FROM medical_records ORDER BY record_date DESC, id DESC";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<MedicalRecord> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapMedicalRecord(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch medical records: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<MedicalRecord> findMedicalRecordsByPatient(Long patientId) {
        String sql = "SELECT id, patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal "
                + "FROM medical_records WHERE patient_id = ? ORDER BY record_date DESC, id DESC";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MedicalRecord> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapMedicalRecord(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch patient medical records: " + ex.getMessage(), ex);
        }
    }

    @Override
    public MedicalRecord saveMedicalRecord(MedicalRecord record) {
        String sql = "INSERT INTO medical_records (patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindMedicalRecordParams(ps, record);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    record.setId(rs.getLong(1));
                }
                return record;
            }
        } catch (SQLException ex) {
            if (FK_VIOLATION_SQL_STATE.equals(ex.getSQLState())) {
                throw new IllegalArgumentException("Referenced patient or doctor does not exist.");
            }
            throw new IllegalStateException("Failed to save medical record: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteMedicalRecord(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Medical record ID is required for deletion.");
        }
        String sql = "DELETE FROM medical_records WHERE id = ?";
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to delete medical record: " + ex.getMessage(), ex);
        }
    }

    private void safeRollback(Connection conn, Exception original) {
        try {
            conn.rollback();
        } catch (SQLException suppressed) {
            original.addSuppressed(suppressed);
        }
    }

    private void bindPatientParams(PreparedStatement ps, Patient patient) throws SQLException {
        ps.setString(1, patient.getFullName());
        ps.setDate(2, Date.valueOf(patient.getDateOfBirth()));
        ps.setString(3, patient.getGender());
        ps.setString(4, patient.getPhone());
        ps.setString(5, patient.getEmail());
        ps.setString(6, patient.getAddress());
        ps.setString(7, patient.getBloodType());
        ps.setString(8, patient.getAllergies());
    }

    private void bindDoctorParams(PreparedStatement ps, Doctor doctor) throws SQLException {
        ps.setString(1, doctor.getFullName());
        ps.setString(2, doctor.getSpecialization().name());
        ps.setString(3, doctor.getLicenseNumber());
        ps.setString(4, doctor.getPhone());
        ps.setBigDecimal(5, doctor.getConsultationFee());
        ps.setString(6, doctor.serializeWorkingDays());
        ps.setInt(7, doctor.getStartHour());
        ps.setInt(8, doctor.getEndHour());
        ps.setInt(9, doctor.getSlotMinutes());
    }

    private void bindMedicalRecordParams(PreparedStatement ps, MedicalRecord record) throws SQLException {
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

        // Clear subtype-specific columns uniformly before setting subtype values
        for (int i = 7; i <= 18; i++) {
            if (i == 13) {
                ps.setNull(i, Types.INTEGER);
            } else {
                ps.setNull(i, Types.VARCHAR);
            }
        }
        ps.setBoolean(19, false);

        if (record instanceof PatientHistoryRecord history) {
            ps.setString(7, history.getDiagnosis());
            ps.setString(8, history.getPastConditions());
            ps.setString(9, history.getFamilyHistory());
        } else if (record instanceof PrescriptionRecord rx) {
            ps.setString(10, rx.getMedicationName());
            ps.setString(11, rx.getDosage());
            ps.setString(12, rx.getFrequency());
            ps.setInt(13, rx.getDurationDays());
            ps.setString(14, rx.getInstructions());
        } else if (record instanceof LabResultRecord lab) {
            ps.setString(15, lab.getTestName());
            ps.setString(16, lab.getTestValue());
            ps.setString(17, lab.getUnit());
            ps.setString(18, lab.getReferenceRange());
            ps.setBoolean(19, lab.isAbnormal());
        }
    }

    private Patient mapPatient(ResultSet rs) throws SQLException {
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

    private Doctor mapDoctor(ResultSet rs) throws SQLException {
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

    private Appointment mapAppointment(ResultSet rs) throws SQLException {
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

    private MedicalRecord mapMedicalRecord(ResultSet rs) throws SQLException {
        long doctorIdVal = rs.getLong("doctor_id");
        Long doctorId = rs.wasNull() ? null : doctorIdVal;
        MedicalRecordType type = MedicalRecordType.fromString(rs.getString("record_type"));

        MedicalRecordRequest req = MedicalRecordRequest.builder()
                .id(rs.getLong("id"))
                .patientId(rs.getLong("patient_id"))
                .doctorId(doctorId)
                .recordType(type)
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
                .abnormal(rs.getBoolean("is_abnormal"))
                .build();
        return MedicalRecordFactory.createRecord(req);
    }
}

