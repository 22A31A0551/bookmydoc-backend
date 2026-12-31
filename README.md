# BookMyDOC — Appointment Booking REST API

A backend REST API built with **Java**, **Spring Boot**, **Spring Data JPA**, **Flyway**, and **PostgreSQL** for managing doctors, patients, and appointment bookings—with concurrency-safe double-booking prevention.

---

## 1. Tech Stack & Versions

* **Java:** 21 (compiled & tested on JDK 23)
* **Spring Boot:** 4.2.1 (with Maven Wrapper `mvnw` / `mvnw.cmd`)
* **Database:** PostgreSQL 16 (`postgres:16-alpine` via Docker Compose)
* **Migrations:** Flyway (`V1__init_schema.sql`, `V2__seed_data.sql`)
* **Testing:** JUnit 5 & Mockito

---

## 2. Prerequisites

* **Java 17+** (Java 21 or 23 recommended)
* **Docker & Docker Compose** (Docker Desktop running)
* *(No global Maven installation required—use `./mvnw` or `.\mvnw.cmd`)*

---

## 3. Setup & Running the Project

1. **Create your `.env` file** from the example template:
   ```powershell
   Copy-Item .env.example .env
   ```
   *(If port `5432` is already used by a local PostgreSQL service, update `POSTGRES_PORT` and `DB_URL` in `.env`, e.g., to `55432`.)*

2. **Start PostgreSQL with Docker Compose:**
   ```powershell
   docker compose up -d
   ```

3. **Run the Spring Boot application:**
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Flyway will automatically create the schema (`V1__init_schema.sql`) and seed **5 doctors** and **3 patients** (`V2__seed_data.sql`). The API runs at `http://localhost:8080`.

4. **Run unit tests:**
   ```powershell
   .\mvnw.cmd test -Dtest=AppointmentServiceTest
   ```

---

## 4. Database Schema

Managed via Flyway in `src/main/resources/db/migration/`:

* **`doctors`**: `id` (PK), `name`, `specialty`, `consultation_fee`, `experience_years`
  * Index `idx_doctors_specialty` on `LOWER(specialty)` for fast case-insensitive specialty filtering.
* **`patients`**: `id` (PK), `name`, `phone`, `email` (UNIQUE)
* **`appointments`**: `id` (PK), `doctor_id` (FK → `doctors.id`), `patient_id` (FK → `patients.id`), `appointment_time`, `status` (`BOOKED` | `CANCELLED`), `created_at`
  * Index `idx_appointments_patient_id` on `patient_id` for `GET /appointments?patientId=`.
  * **Partial Unique Index `uq_doctor_active_appointment`** on `(doctor_id, appointment_time) WHERE status = 'BOOKED'`.

---

## 5. Preventing Double Booking Under Concurrency

An application-level `exists(...)` check alone is **not** thread-safe: two concurrent requests for the same doctor and time slot can both pass the check before either `INSERT` executes.

This project protects data integrity at **two layers**:

1. **Database-Level Partial Unique Index (Primary Guarantee):**
   ```sql
   CREATE UNIQUE INDEX uq_doctor_active_appointment
       ON appointments (doctor_id, appointment_time)
       WHERE status = 'BOOKED';
   ```
   * Even if multiple concurrent requests arrive simultaneously, PostgreSQL guarantees only **one** `INSERT` with `status = 'BOOKED'` can succeed for a given `(doctor_id, appointment_time)`.
   * Because of `WHERE status = 'BOOKED'`, cancelling an appointment (`status = 'CANCELLED'`) immediately frees that slot so another patient can book it, while preserving booking history.

2. **Service-Level Flush & Exception Translation (`AppointmentService`):**
   * Performs a fast pre-check (`existsByDoctorIdAndAppointmentTimeAndStatus`) to fail early in normal cases.
   * Calls `appointmentRepository.saveAndFlush(appointment)` inside a `try/catch (DataIntegrityViolationException)` block so any race-condition constraint violation is caught immediately and mapped to `SlotAlreadyBookedException` (**`409 Conflict`**) via `@RestControllerAdvice`.

---

## 6. API Endpoints & Example Requests

### List Doctors (Optional Specialty Filter)
```bash
curl -X GET "http://localhost:8080/doctors"
curl -X GET "http://localhost:8080/doctors?specialty=Cardiology"
```

### Get Doctor by ID
```bash
curl -X GET "http://localhost:8080/doctors/1"
```

### Book an Appointment
```bash
curl -X POST "http://localhost:8080/appointments" \
  -H "Content-Type: application/json" \
  -d '{
    "doctorId": 1,
    "patientId": 2,
    "appointmentTime": "2027-01-05T10:30:00"
  }'
```

### List Appointments for a Patient
```bash
curl -X GET "http://localhost:8080/appointments?patientId=2"
```

### Cancel an Appointment
```bash
curl -X DELETE "http://localhost:8080/appointments/1"
```

---

## 7. Assumptions & What I Would Do Next

### Assumptions
* Each `appointmentTime` timestamp uniquely identifies a discrete appointment slot for a doctor.
* `DELETE /appointments/{id}` performs a soft cancellation (`status = CANCELLED`) so audit history is retained, and is idempotent if called on an already-cancelled appointment.

### What I Would Do Next (Bonus / Production Enhancements)
* Add a **Testcontainers** integration test using `ExecutorService` + `CountDownLatch` to verify concurrent `POST /appointments` requests against a real PostgreSQL container.
* Add **pagination & sorting** (`Pageable`) to `GET /doctors`.
* Add `GET /doctors/{id}/availability?date=` to compute open time slots for a given date.
* Add **Swagger / OpenAPI** (`springdoc-openapi`) documentation and a **Dockerfile** for the Spring Boot service in `docker-compose.yml`.
