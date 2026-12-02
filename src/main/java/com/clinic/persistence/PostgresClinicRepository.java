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
 * Hydrates {@link Doctor} and {@link MedicalRecord} rows via {@link DoctorFactory} and {@link MedicalRecordFactory}.
 */
public class PostgresClinicRepository implements ClinicRepository {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String FK_VIOLATION = "23503";

    private static final String SELECT_PATIENT =
            "SELECT id, full_name, date_of_birth, gender, phone, email, address, blood_type, allergies FROM patients ";
    private static final String SELECT_DOCTOR =
            "SELECT id, full_name, specialization, license_number, phone, consultation_fee, working_days, start_hour, end_hour, slot_minutes FROM doctors ";
    private static final String SELECT_APPOINTMENT =
            "SELECT id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes FROM appointments ";
    private static final String SELECT_RECORD =
            "SELECT id, patient_id, doctor_id, record_type, title, record_date, summary, "
                    + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                    + "test_name, test_value, unit, reference_range, is_abnormal FROM medical_records ";

    private final DatabaseConnectionManager connectionManager;

    public PostgresClinicRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public String getStorageLabel() {
        DatabaseConfig cfg = connectionManager.getConfig();
        return "PostgreSQL (" + cfg.getHost() + ":" + cfg.getPort() + "/" + cfg.getDatabaseName() + ")";
    }

    // --- Patients ---

    @Override
    public List<Patient> findAllPatients() {
        return queryList(SELECT_PATIENT + "ORDER BY id", ps -> {}, this::mapPatient, "fetch patients");
    }

    @Override
    public Optional<Patient> findPatientById(Long id) {
        return id == null ? Optional.empty()
                : queryOne(SELECT_PATIENT + "WHERE id = ?", ps -> ps.setLong(1, id), this::mapPatient, "fetch patient");
    }

    @Override
    public List<Patient> searchPatients(String query) {
        if (query == null || query.isBlank()) {
            return findAllPatients();
        }
        String pattern = "%" + query.trim() + "%";
        return queryList(
                SELECT_PATIENT + "WHERE full_name ILIKE ? OR phone ILIKE ? OR COALESCE(email, '') ILIKE ? ORDER BY id",
                ps -> { ps.setString(1, pattern); ps.setString(2, pattern); ps.setString(3, pattern); },
                this::mapPatient,
                "search patients"
        );
    }

    @Override
    public Patient savePatient(Patient patient) {
        String sql = "INSERT INTO patients (full_name, date_of_birth, gender, phone, email, address, blood_type, allergies) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        patient.setId(insertReturningId(sql, ps -> bindPatientParams(ps, patient), "save patient"));
        return patient;
    }

    @Override
    public Patient updatePatient(Patient patient) {
        if (patient == null || patient.getId() == null) {
            throw new IllegalArgumentException("Patient ID is required for update.");
        }
        String sql = "UPDATE patients SET full_name = ?, date_of_birth = ?, gender = ?, phone = ?, "
                + "email = ?, address = ?, blood_type = ?, allergies = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        int rows = executeUpdate(sql, ps -> { bindPatientParams(ps, patient); ps.setLong(9, patient.getId()); }, "update patient");
        if (rows == 0) {
            throw new IllegalArgumentException("Patient not found with ID: " + patient.getId());
        }
        return patient;
    }

    @Override
    public void deletePatient(Long id) {
        deleteById("patients", id, "Patient");
    }

    // --- Doctors ---

    @Override
    public List<Doctor> findAllDoctors() {
        return queryList(SELECT_DOCTOR + "ORDER BY id", ps -> {}, this::mapDoctor, "fetch doctors");
    }

    @Override
    public Optional<Doctor> findDoctorById(Long id) {
        return id == null ? Optional.empty()
                : queryOne(SELECT_DOCTOR + "WHERE id = ?", ps -> ps.setLong(1, id), this::mapDoctor, "fetch doctor");
    }

    @Override
    public List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization) {
        if (specialization == null) {
            return findAllDoctors();
        }
        return queryList(
                SELECT_DOCTOR + "WHERE specialization = ? ORDER BY id",
                ps -> ps.setString(1, specialization.name()),
                this::mapDoctor,
                "filter doctors"
        );
    }

    @Override
    public Doctor saveDoctor(Doctor doctor) {
        String sql = "INSERT INTO doctors (full_name, specialization, license_number, phone, consultation_fee, "
                + "working_days, start_hour, end_hour, slot_minutes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try {
            doctor.setId(insertReturningId(sql, ps -> bindDoctorParams(ps, doctor), "save doctor"));
            return doctor;
        } catch (IllegalStateException ex) {
            throw translateDoctorDuplicate(ex, doctor);
        }
    }

    @Override
    public Doctor updateDoctor(Doctor doctor) {
        if (doctor == null || doctor.getId() == null) {
            throw new IllegalArgumentException("Doctor ID is required for update.");
        }
        String sql = "UPDATE doctors SET full_name = ?, specialization = ?, license_number = ?, phone = ?, "
                + "consultation_fee = ?, working_days = ?, start_hour = ?, end_hour = ?, slot_minutes = ? WHERE id = ?";
        try {
            int rows = executeUpdate(sql, ps -> { bindDoctorParams(ps, doctor); ps.setLong(10, doctor.getId()); }, "update doctor");
            if (rows == 0) {
                throw new IllegalArgumentException("Doctor not found with ID: " + doctor.getId());
            }
            return doctor;
        } catch (IllegalStateException ex) {
            throw translateDoctorDuplicate(ex, doctor);
        }
    }

    @Override
    public void deleteDoctor(Long id) {
        deleteById("doctors", id, "Doctor");
    }

    // --- Appointments ---

    @Override
    public List<Appointment> findAllAppointments() {
        return queryList(SELECT_APPOINTMENT + "ORDER BY appointment_date, time_slot", ps -> {}, this::mapAppointment, "fetch appointments");
    }

    @Override
    public Optional<Appointment> findAppointmentById(Long id) {
        return id == null ? Optional.empty()
                : queryOne(SELECT_APPOINTMENT + "WHERE id = ?", ps -> ps.setLong(1, id), this::mapAppointment, "fetch appointment");
    }

    @Override
    public List<Appointment> findAppointmentsByDoctorAndDate(Long doctorId, LocalDate date) {
        return queryList(
                SELECT_APPOINTMENT + "WHERE doctor_id = ? AND appointment_date = ? ORDER BY time_slot",
                ps -> { ps.setLong(1, doctorId); ps.setDate(2, Date.valueOf(date)); },
                this::mapAppointment,
                "fetch doctor appointments"
        );
    }

    @Override
    public Appointment bookAppointmentAtomically(Appointment appointment) {
        String checkSql = "SELECT 1 FROM appointments WHERE doctor_id = ? AND appointment_date = ? AND time_slot = ? AND status <> 'CANCELLED'";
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
                if (UNIQUE_VIOLATION.equals(ex.getSQLState())) {
                    throw new IllegalStateException("Slot " + appointment.getTimeSlot()
                            + " on " + appointment.getAppointmentDate() + " is already booked.");
                }
                if (FK_VIOLATION.equals(ex.getSQLState())) {
                    throw new IllegalArgumentException("Referenced patient or doctor does not exist.");
                }
                throw ex;
            } catch (RuntimeException ex) {
                safeRollback(conn, ex);
                throw ex;
            } finally {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) { }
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
        try {
            int rows = executeUpdate(sql, ps -> {
                ps.setString(1, status.name());
                if (notes == null) {
                    ps.setLong(2, appointmentId);
                } else {
                    ps.setString(2, notes);
                    ps.setLong(3, appointmentId);
                }
            }, "update appointment status");
            if (rows == 0) {
                throw new IllegalArgumentException("Appointment not found with ID: " + appointmentId);
            }
        } catch (IllegalStateException ex) {
            if (ex.getCause() instanceof SQLException sqlEx && UNIQUE_VIOLATION.equals(sqlEx.getSQLState())) {
                throw new IllegalStateException("Cannot reactivate appointment because the slot is already booked.");
            }
            throw ex;
        }
    }

    @Override
    public Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, LocalTime newTimeSlot) {
        String sql = "UPDATE appointments SET appointment_date = ?, time_slot = ?, status = 'SCHEDULED' "
                + "WHERE id = ? RETURNING id, patient_id, doctor_id, appointment_date, time_slot, status, reason, notes";
        try {
            return queryOne(sql, ps -> {
                ps.setDate(1, Date.valueOf(newDate));
                ps.setTime(2, Time.valueOf(newTimeSlot));
                ps.setLong(3, appointmentId);
            }, this::mapAppointment, "reschedule appointment")
                    .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));
        } catch (IllegalStateException ex) {
            if (ex.getCause() instanceof SQLException sqlEx && UNIQUE_VIOLATION.equals(sqlEx.getSQLState())) {
                throw new IllegalStateException("Target slot " + newTimeSlot + " on " + newDate + " is already booked.");
            }
            throw ex;
        }
    }

    // --- Medical Records ---

    @Override
    public List<MedicalRecord> findAllMedicalRecords() {
        return queryList(SELECT_RECORD + "ORDER BY record_date DESC, id DESC", ps -> {}, this::mapMedicalRecord, "fetch medical records");
    }

    @Override
    public List<MedicalRecord> findMedicalRecordsByPatient(Long patientId) {
        return queryList(SELECT_RECORD + "WHERE patient_id = ? ORDER BY record_date DESC, id DESC",
                ps -> ps.setLong(1, patientId), this::mapMedicalRecord, "fetch patient medical records");
    }

    @Override
    public MedicalRecord saveMedicalRecord(MedicalRecord record) {
        String sql = "INSERT INTO medical_records (patient_id, doctor_id, record_type, title, record_date, summary, "
                + "diagnosis, past_conditions, family_history, medication_name, dosage, frequency, duration_days, instructions, "
                + "test_name, test_value, unit, reference_range, is_abnormal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try {
            record.setId(insertReturningId(sql, ps -> bindMedicalRecordParams(ps, record), "save medical record"));
            return record;
        } catch (IllegalStateException ex) {
            if (ex.getCause() instanceof SQLException sqlEx && FK_VIOLATION.equals(sqlEx.getSQLState())) {
                throw new IllegalArgumentException("Referenced patient or doctor does not exist.");
            }
            throw ex;
        }
    }

    @Override
    public void deleteMedicalRecord(Long id) {
        deleteById("medical_records", id, "Medical record");
    }

    // --- Shared JDBC Helpers ---

    @FunctionalInterface
    private interface ParamBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private <T> List<T> queryList(String sql, ParamBinder binder, RowMapper<T> mapper, String action) {
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapper.map(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to " + action + ": " + ex.getMessage(), ex);
        }
    }

    private <T> Optional<T> queryOne(String sql, ParamBinder binder, RowMapper<T> mapper, String action) {
        List<T> rows = queryList(sql, binder, mapper, action);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private long insertReturningId(String sql, ParamBinder binder, String action) {
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new SQLException("INSERT did not return generated ID.");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to " + action + ": " + ex.getMessage(), ex);
        }
    }

    private int executeUpdate(String sql, ParamBinder binder, String action) {
        try (Connection conn = connectionManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to " + action + ": " + ex.getMessage(), ex);
        }
    }

    private void deleteById(String table, Long id, String entityName) {
        if (id == null) {
            throw new IllegalArgumentException(entityName + " ID is required for deletion.");
        }
        executeUpdate("DELETE FROM " + table + " WHERE id = ?", ps -> ps.setLong(1, id), "delete " + entityName.toLowerCase());
    }

    private RuntimeException translateDoctorDuplicate(IllegalStateException ex, Doctor doctor) {
        if (ex.getCause() instanceof SQLException sqlEx && UNIQUE_VIOLATION.equals(sqlEx.getSQLState())) {
            return new IllegalArgumentException("A doctor with license number '" + doctor.getLicenseNumber() + "' already exists.");
        }
        return ex;
    }

    private void safeRollback(Connection conn, Exception original) {
        try {
            conn.rollback();
        } catch (SQLException suppressed) {
            original.addSuppressed(suppressed);
        }
    }

    // --- Row Mapping & Parameter Binding ---

    private void bindPatientParams(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1, p.getFullName());
        ps.setDate(2, Date.valueOf(p.getDateOfBirth()));
        ps.setString(3, p.getGender());
        ps.setString(4, p.getPhone());
        ps.setString(5, p.getEmail());
        ps.setString(6, p.getAddress());
        ps.setString(7, p.getBloodType());
        ps.setString(8, p.getAllergies());
    }

    private void bindDoctorParams(PreparedStatement ps, Doctor d) throws SQLException {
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

        for (int i = 7; i <= 18; i++) {
            ps.setNull(i, i == 13 ? Types.INTEGER : Types.VARCHAR);
        }
        ps.setBoolean(19, false);

        if (record instanceof PatientHistoryRecord h) {
            ps.setString(7, h.getDiagnosis());
            ps.setString(8, h.getPastConditions());
            ps.setString(9, h.getFamilyHistory());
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
                rs.getLong("id"), rs.getString("full_name"), rs.getDate("date_of_birth").toLocalDate(),
                rs.getString("gender"), rs.getString("phone"), rs.getString("email"),
                rs.getString("address"), rs.getString("blood_type"), rs.getString("allergies")
        );
    }

    private Doctor mapDoctor(ResultSet rs) throws SQLException {
        return DoctorFactory.createDoctor(
                DoctorSpecialization.fromString(rs.getString("specialization")),
                rs.getLong("id"), rs.getString("full_name"), rs.getString("license_number"),
                rs.getString("phone"), rs.getBigDecimal("consultation_fee"),
                Doctor.parseWorkingDays(rs.getString("working_days")),
                rs.getInt("start_hour"), rs.getInt("end_hour"), rs.getInt("slot_minutes")
        );
    }

    private Appointment mapAppointment(ResultSet rs) throws SQLException {
        return new Appointment(
                rs.getLong("id"), rs.getLong("patient_id"), rs.getLong("doctor_id"),
                rs.getDate("appointment_date").toLocalDate(), rs.getTime("time_slot").toLocalTime(),
                AppointmentStatus.fromString(rs.getString("status")), rs.getString("reason"), rs.getString("notes")
        );
    }

    private MedicalRecord mapMedicalRecord(ResultSet rs) throws SQLException {
        long doctorVal = rs.getLong("doctor_id");
        Long doctorId = rs.wasNull() ? null : doctorVal;
        return MedicalRecordFactory.createRecord(
                MedicalRecordRequest.builder()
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
                        .abnormal(rs.getBoolean("is_abnormal"))
        );
    }
}
