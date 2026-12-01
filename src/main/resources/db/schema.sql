-- Medical Clinic Management System - PostgreSQL Schema
-- Safe to execute repeatedly (idempotent DDL)

CREATE TABLE IF NOT EXISTS patients (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(150) NOT NULL,
    date_of_birth   DATE NOT NULL,
    gender          VARCHAR(20) NOT NULL,
    phone           VARCHAR(40) NOT NULL,
    email           VARCHAR(150),
    address         VARCHAR(255),
    blood_type      VARCHAR(10),
    allergies       TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS doctors (
    id                  BIGSERIAL PRIMARY KEY,
    full_name           VARCHAR(150) NOT NULL,
    specialization      VARCHAR(50) NOT NULL,
    license_number      VARCHAR(60) NOT NULL UNIQUE,
    phone               VARCHAR(40) NOT NULL,
    consultation_fee    NUMERIC(10, 2) NOT NULL,
    working_days        VARCHAR(100) NOT NULL,
    start_hour          INT NOT NULL CHECK (start_hour >= 0 AND start_hour <= 23),
    end_hour            INT NOT NULL CHECK (end_hour > start_hour AND end_hour <= 24),
    slot_minutes        INT NOT NULL CHECK (slot_minutes > 0 AND slot_minutes <= 120),
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS appointments (
    id                  BIGSERIAL PRIMARY KEY,
    patient_id          BIGINT NOT NULL REFERENCES patients(id) ON DELETE CASCADE,
    doctor_id           BIGINT NOT NULL REFERENCES doctors(id) ON DELETE CASCADE,
    appointment_date    DATE NOT NULL,
    time_slot           TIME NOT NULL,
    status              VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    reason              VARCHAR(255) NOT NULL,
    notes               TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Prevent double-booking active appointments for the same doctor, date, and time slot
CREATE UNIQUE INDEX IF NOT EXISTS uq_active_doctor_slot
    ON appointments (doctor_id, appointment_date, time_slot)
    WHERE status <> 'CANCELLED';

CREATE TABLE IF NOT EXISTS medical_records (
    id                  BIGSERIAL PRIMARY KEY,
    patient_id          BIGINT NOT NULL REFERENCES patients(id) ON DELETE CASCADE,
    doctor_id           BIGINT REFERENCES doctors(id) ON DELETE SET NULL,
    record_type         VARCHAR(40) NOT NULL,
    title               VARCHAR(180) NOT NULL,
    record_date         DATE NOT NULL,
    summary             TEXT,
    -- Patient History fields
    diagnosis           VARCHAR(255),
    past_conditions     TEXT,
    family_history      TEXT,
    -- Prescription fields
    medication_name     VARCHAR(150),
    dosage              VARCHAR(80),
    frequency           VARCHAR(80),
    duration_days       INT,
    instructions        TEXT,
    -- Lab Result fields
    test_name           VARCHAR(150),
    test_value          VARCHAR(80),
    unit                VARCHAR(40),
    reference_range     VARCHAR(100),
    is_abnormal         BOOLEAN DEFAULT FALSE,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

