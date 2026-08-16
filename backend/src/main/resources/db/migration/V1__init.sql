CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    first_name      VARCHAR(80)  NOT NULL,
    last_name       VARCHAR(80)  NOT NULL,
    phone           VARCHAR(40),
    role            VARCHAR(20)  NOT NULL,
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT users_role_chk CHECK (role IN ('ADMIN', 'DOCTOR', 'NURSE', 'PATIENT'))
);

CREATE TABLE doctor_profiles (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL UNIQUE REFERENCES users (id),
    specialty       VARCHAR(120) NOT NULL,
    bio             TEXT,
    license_number  VARCHAR(80)
);

CREATE TABLE nurse_profiles (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL UNIQUE REFERENCES users (id),
    department      VARCHAR(120) NOT NULL
);

CREATE TABLE patient_profiles (
    id                         BIGSERIAL PRIMARY KEY,
    user_id                    BIGINT      NOT NULL UNIQUE REFERENCES users (id),
    date_of_birth              DATE        NOT NULL,
    blood_type                 VARCHAR(8),
    emergency_contact_name     VARCHAR(120),
    emergency_contact_phone    VARCHAR(40),
    insurance_number           VARCHAR(80)
);

CREATE TABLE doctor_availability (
    id              BIGSERIAL PRIMARY KEY,
    doctor_id       BIGINT      NOT NULL REFERENCES doctor_profiles (id) ON DELETE CASCADE,
    day_of_week     SMALLINT    NOT NULL,
    start_time      TIME        NOT NULL,
    end_time        TIME        NOT NULL,
    CONSTRAINT availability_day_chk CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT availability_window_chk CHECK (end_time > start_time),
    CONSTRAINT availability_unique UNIQUE (doctor_id, day_of_week, start_time, end_time)
);

CREATE TABLE time_off_blocks (
    id              BIGSERIAL PRIMARY KEY,
    doctor_id       BIGINT      NOT NULL REFERENCES doctor_profiles (id) ON DELETE CASCADE,
    start_at        TIMESTAMPTZ NOT NULL,
    end_at          TIMESTAMPTZ NOT NULL,
    reason          VARCHAR(255),
    CONSTRAINT time_off_window_chk CHECK (end_at > start_at)
);

CREATE TABLE appointments (
    id              BIGSERIAL PRIMARY KEY,
    patient_id      BIGINT      NOT NULL REFERENCES patient_profiles (id),
    doctor_id       BIGINT      NOT NULL REFERENCES doctor_profiles (id),
    start_at        TIMESTAMPTZ NOT NULL,
    end_at          TIMESTAMPTZ NOT NULL,
    status          VARCHAR(20) NOT NULL,
    reason          VARCHAR(500) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT appointments_window_chk CHECK (end_at > start_at),
    CONSTRAINT appointments_status_chk CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED', 'NO_SHOW'))
);

CREATE INDEX idx_appointments_doctor_start ON appointments (doctor_id, start_at);
CREATE INDEX idx_appointments_patient_start ON appointments (patient_id, start_at);
CREATE INDEX idx_appointments_status ON appointments (status);

-- Database-level guarantee: a doctor cannot have two active overlapping visits.
ALTER TABLE appointments
    ADD CONSTRAINT no_doctor_double_booking
    EXCLUDE USING gist (
        doctor_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    )
    WHERE (status <> 'CANCELLED');

CREATE TABLE medical_history_entries (
    id              BIGSERIAL PRIMARY KEY,
    patient_id      BIGINT      NOT NULL REFERENCES patient_profiles (id),
    author_id       BIGINT      NOT NULL REFERENCES users (id),
    title           VARCHAR(200) NOT NULL,
    body            TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_history_patient ON medical_history_entries (patient_id, created_at DESC);

CREATE TABLE visit_notes (
    id              BIGSERIAL PRIMARY KEY,
    appointment_id  BIGINT      NOT NULL REFERENCES appointments (id),
    author_id       BIGINT      NOT NULL REFERENCES users (id),
    body            TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_visit_notes_appointment ON visit_notes (appointment_id, created_at DESC);

CREATE TABLE prescriptions (
    id              BIGSERIAL PRIMARY KEY,
    appointment_id  BIGINT      NOT NULL REFERENCES appointments (id),
    patient_id      BIGINT      NOT NULL REFERENCES patient_profiles (id),
    doctor_id       BIGINT      NOT NULL REFERENCES doctor_profiles (id),
    medication      VARCHAR(200) NOT NULL,
    dosage          VARCHAR(120) NOT NULL,
    instructions    TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    supersedes_id   BIGINT      REFERENCES prescriptions (id)
);

CREATE INDEX idx_prescriptions_patient ON prescriptions (patient_id, created_at DESC);
CREATE INDEX idx_prescriptions_appointment ON prescriptions (appointment_id, created_at DESC);
