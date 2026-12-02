# Medical Clinic Management System (PulseCare)

A Java 21 desktop application with a modern Swing + FlatLaf GUI and PostgreSQL JDBC persistence for managing patient records, doctor schedules, appointments, and medical histories.

## Design Patterns Implemented

### Singleton Pattern
1. **`PatientDatabaseManager`** (`com.clinic.singleton.PatientDatabaseManager`):
   - Thread-safe double-checked locking Singleton with `ReentrantReadWriteLock`.
   - Centralizes patient registration, updates, search, and deletion across all UI views and services.
2. **`AppointmentSchedulingSystem`** (`com.clinic.singleton.AppointmentSchedulingSystem`):
   - Thread-safe double-checked locking Singleton with synchronized slot verification and atomic booking.
   - Generates available slots from each doctor's working days/hours/slot duration and prevents double-booking (backed by a PostgreSQL partial unique index `uq_active_doctor_slot`).

### Factory Pattern
1. **`DoctorFactory`** (`com.clinic.factory.DoctorFactory`):
   - Instantiates concrete `Doctor` subclasses (`Cardiologist`, `Neurologist`, `GeneralPractitioner`) based on `DoctorSpecialization`, each carrying specialty-specific fees, slot durations, clinical focus, and diagnostic capabilities.
2. **`MedicalRecordFactory`** (`com.clinic.factory.MedicalRecordFactory`):
   - Instantiates concrete `MedicalRecord` subtypes (`PatientHistoryRecord`, `PrescriptionRecord`, `LabResultRecord`) based on `MedicalRecordType`.

## SOLID Principles Applied (3 Principles)

1. **Single Responsibility Principle (SRP):**
   - Each class has a single focused responsibility: `ThemeManager` handles FlatLaf theme setup/toggling, `ClinicMainFrame` handles window navigation, `DatabaseConfig` handles properties I/O, `SchemaInitializer` handles DDL execution, `DoctorFactory` / `MedicalRecordFactory` handle object creation, and `PatientDatabaseManager` / `AppointmentSchedulingSystem` handle patient & slot rules.
2. **Interface Segregation Principle (ISP):**
   - Persistence is split into four small, role-specific interfaces: `PatientRepository`, `DoctorRepository`, `AppointmentRepository`, and `MedicalRecordRepository` (united by `ClinicRepository`). `PatientDatabaseManager` depends only on `PatientRepository`, and `AppointmentSchedulingSystem` depends only on the repositories it actually uses.
3. **Dependency Inversion Principle (DIP):**
   - High-level Singletons (`PatientDatabaseManager`, `AppointmentSchedulingSystem`) and `ClinicAppController` depend on repository interfaces rather than concrete storage classes (`PostgresClinicRepository` or `InMemoryClinicRepository`), allowing seamless switching between PostgreSQL and In-Memory mode.

## Connecting PostgreSQL

You can connect to PostgreSQL in either of two ways:

1. **Directly inside the GUI (Recommended):**
   - Launch the app and click **PostgreSQL Settings** in the top-right header.
   - Enter your Host (`localhost`), Port (`5432`), Database Name (`clinic_db`), Username (`postgres`), and Password.
   - Keep **"Auto-create database & tables (schema.sql)"** checked, click **Test Connection**, then **Connect & Save**.
2. **Via Configuration File or Environment Variables:**
   - Copy `config/db.properties.example` to `config/db.properties` and set `db.password`, or set `CLINIC_DB_HOST`, `CLINIC_DB_PORT`, `CLINIC_DB_NAME`, `CLINIC_DB_USER`, `CLINIC_DB_PASSWORD`.
   - Schema DDL is in `src/main/resources/db/schema.sql`.

## Running Tests & Application

- **Run unit tests:**
  ```powershell
  .\test.ps1
  ```
- **Build & run desktop GUI:**
  ```powershell
  .\run.ps1
  ```
  Or open `pom.xml` directly in IntelliJ IDEA and run `com.clinic.Main`.

