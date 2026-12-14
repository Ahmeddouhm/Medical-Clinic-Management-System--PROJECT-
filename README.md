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

### Observer Pattern
- **`ClinicObserver`** (`com.clinic.observer.ClinicObserver`) & **`ClinicAppController`** (`com.clinic.ui.ClinicAppController`):
  - `ClinicAppController` acts as the Subject (`addObserver`, `removeObserver`, `notifyObservers`).
  - `ClinicMainFrame` and all 5 UI panels implement `ClinicObserver` to refresh automatically whenever clinic data changes.

### Decorator Pattern
- **`MedicalRecordDecorator`**, **`UrgentRecordDecorator`**, **`ConfidentialRecordDecorator`** (`com.clinic.decorator`):
  - Dynamically wrap any `MedicalRecord` to add `[URGENT]` review alerts or `[CONFIDENTIAL]` summary masking in `MedicalRecordsPanel` without modifying the core record subclasses.

### Adapter Pattern
- **`ExternalLabReport`** & **`ExternalLabReportAdapter`** (`com.clinic.adapter`):
  - Adapts an external lab report's incompatible interface (`fetchAnalyteName`, `fetchNumericReading`, `fetchReportDateText`, etc.) into a standard `LabResultRecord` / `MedicalRecord` for saving and display.

## SOLID Principles Applied (3 Principles)

1. **Single Responsibility Principle (SRP):**
   - Each class has a single focused responsibility: `ThemeManager` handles FlatLaf theme setup/toggling, `ClinicMainFrame` handles window navigation, `DatabaseConnection` holds the PostgreSQL connection string, `DoctorFactory` / `MedicalRecordFactory` handle object creation, and `PatientDatabaseManager` / `AppointmentSchedulingSystem` handle patient & slot rules.
2. **Interface Segregation Principle (ISP):**
   - Persistence is split into four small, role-specific interfaces: `PatientRepository`, `DoctorRepository`, `AppointmentRepository`, and `MedicalRecordRepository` (united by `ClinicRepository`). `PatientDatabaseManager` depends only on `PatientRepository`, and `AppointmentSchedulingSystem` depends only on the repositories it actually uses.
3. **Dependency Inversion Principle (DIP):**
   - High-level Singletons (`PatientDatabaseManager`, `AppointmentSchedulingSystem`) and `ClinicAppController` depend on repository interfaces rather than concrete storage classes (`PostgresClinicRepository` or `InMemoryClinicRepository`), allowing seamless switching between PostgreSQL and In-Memory mode.

## PostgreSQL Connection

- The PostgreSQL connection string is defined as a single `CONNECTION_STRING` constant in `src/main/java/com/clinic/persistence/DatabaseConnection.java`.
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

