# Implementation Plan: Medical Clinic Management System

## Overview
Build a Java 21 desktop application with a clean modern Swing + FlatLaf GUI and PostgreSQL JDBC persistence for managing patient records, doctor specializations & schedules, appointments, and medical histories. The architecture explicitly demonstrates two **Singleton** managers (`PatientDatabaseManager`, `AppointmentSchedulingSystem`) and two **Factory** hierarchies (`DoctorFactory`, `MedicalRecordFactory`).

## Architecture Decisions
- **Build & Tooling:** Standard Maven project (`pom.xml`) targeting Java 21 with `org.postgresql:postgresql` (42.7.5), `com.formdev:flatlaf` (3.5.4), and JUnit 5 (`junit-jupiter` 5.12.1). Include helper PowerShell scripts (`test.ps1`, `run.ps1`) that ensure `JAVA_HOME` points to JDK 21 and use Maven cleanly.
- **Persistence Abstraction:** `ClinicRepository` interface decouples business singletons from storage, with:
  - `PostgresClinicRepository`: JDBC implementation using `PreparedStatement`, explicit transactions for slot reservation, and automatic schema initialization via `sql/schema.sql`.
  - `InMemoryClinicRepository`: Thread-safe in-memory implementation for fast unit tests and zero-friction startup before the user enters PostgreSQL credentials.
- **Singleton Pattern:**
  - `PatientDatabaseManager`: Thread-safe Singleton (`volatile` + double-checked locking) with `ReentrantReadWriteLock` guarding patient reads/writes and validation.
  - `AppointmentSchedulingSystem`: Thread-safe Singleton (`volatile` + double-checked locking) with synchronized slot-checking and booking logic against doctor working schedules and existing appointments.
- **Factory Pattern:**
  - `DoctorFactory`: Creates `Cardiologist`, `Neurologist`, and `GeneralPractitioner` subclasses of `Doctor`, each encapsulating specialty-specific defaults (slot duration, consultation fee, clinical focus, diagnostic capabilities).
  - `MedicalRecordFactory`: Creates `PatientHistoryRecord`, `PrescriptionRecord`, and `LabResultRecord` subclasses of `MedicalRecord`, each with typed fields, validation, and formatted clinical summaries.
- **Modern GUI:** FlatLaf Light/Dark modern theme with sidebar navigation (`Dashboard`, `Patients`, `Doctors & Schedules`, `Appointments`, `Medical Records`), top connection status pill, and a **PostgreSQL Connection** dialog (host, port, db, user, password, Test Connection, Auto-Create Schema, Seed Sample Data).

## Task List

### Phase 1: Foundation & Factories
- [ ] Task 1: Initialize Maven project (`pom.xml`), database config (`config/db.properties.example`), and `sql/schema.sql`
- [ ] Task 2: Implement `Doctor` hierarchy & `DoctorFactory` with TDD unit tests
- [ ] Task 3: Implement `MedicalRecord` hierarchy & `MedicalRecordFactory` with TDD unit tests

### Checkpoint: Foundation & Factories
- [ ] All factory unit tests pass cleanly with Maven (`mvn test`)

### Phase 2: Singletons & Persistence
- [ ] Task 4: Implement `Patient`, `Appointment`, `ClinicRepository`, and `InMemoryClinicRepository`
- [ ] Task 5: Implement `PatientDatabaseManager` Singleton with TDD unit & concurrency tests
- [ ] Task 6: Implement `AppointmentSchedulingSystem` Singleton with TDD slot-availability & double-booking tests
- [ ] Task 7: Implement `DatabaseConnectionManager`, `SchemaInitializer`, `PostgresClinicRepository`, and `SampleDataSeeder`

### Checkpoint: Core Logic & Persistence
- [ ] All unit tests (including Singleton identity, thread safety, slot conflicts, and Factory tests) pass

### Phase 3: Modern GUI & End-to-End Verification
- [ ] Task 8: Build FlatLaf main shell, sidebar navigation, theme toggle, and `PostgresConfigDialog`
- [ ] Task 9: Build `DashboardPanel`, `PatientsPanel`, and `DoctorsPanel`
- [ ] Task 10: Build `AppointmentsPanel` and `MedicalRecordsPanel`
- [ ] Task 11: Add `README.md`, helper scripts (`run.ps1`, `test.ps1`), verify full build/test/launch, and complete Goldfish code review

### Checkpoint: Complete
- [ ] `mvn test` and `mvn package` pass cleanly
- [ ] GUI launches cleanly and connects to PostgreSQL when configured
- [ ] Goldfish review completed with any high-severity issues resolved

## Risks and Mitigations
| Risk | Impact | Mitigation |
|------|--------|------------|
| User has not yet created the Postgres DB or password differs | Medium | Provide `PostgresConfigDialog` in GUI + `config/db.properties` + In-Memory fallback mode + clear `schema.sql` auto-init |
| Maven defaults to JDK 8 because `JAVA_HOME` is unset | High | Pin Java 21 in `pom.xml`, set `JAVA_HOME` in scripts, verify `mvn test` uses JDK 21 |
| Concurrent appointment double-booking | High | Synchronize booking in `AppointmentSchedulingSystem` + PostgreSQL partial unique index on active slots |

