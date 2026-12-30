CREATE TABLE doctors (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    specialty VARCHAR(100) NOT NULL,
    consultation_fee NUMERIC(10, 2) NOT NULL CHECK (consultation_fee >= 0),
    experience_years INTEGER NOT NULL CHECK (experience_years >= 0)
);

CREATE INDEX idx_doctors_specialty ON doctors (LOWER(specialty));

CREATE TABLE patients (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE
);

CREATE TABLE appointments (
    id BIGSERIAL PRIMARY KEY,
    doctor_id BIGINT NOT NULL REFERENCES doctors(id),
    patient_id BIGINT NOT NULL REFERENCES patients(id),
    appointment_time TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('BOOKED', 'CANCELLED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Prevents two active (BOOKED) appointments for the same doctor at the same time,
-- even under concurrent requests, while allowing CANCELLED slots to be rebooked.
CREATE UNIQUE INDEX uq_doctor_active_appointment
    ON appointments (doctor_id, appointment_time)
    WHERE status = 'BOOKED';

CREATE INDEX idx_appointments_patient_id ON appointments (patient_id);
