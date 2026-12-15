# Medical Clinic Management System (PulseCare) — Project Documentation

## 1. Project Overview

**PulseCare — Medical Clinic Management System** is a Java 21 desktop application built with Swing, FlatLaf, and PostgreSQL JDBC. It enables clinic staff to manage patient profiles, doctor specializations and working schedules, conflict-free appointment slots, and typed medical records (patient histories, prescriptions, and lab results).

### Technology Stack
| Component | Technology / Version |
|---|---|
| Language | Java 21 (`maven.compiler.release=21`) |
| Build Tool | Apache Maven (`maven-shade-plugin` 3.6.0) |
| Desktop UI | Java Swing + FlatLaf `3.5.4` (Light & Dark themes) |
| Database | PostgreSQL (JDBC Driver `org.postgresql:postgresql:42.7.5`) |
| Testing | JUnit 5 (`org.junit.jupiter:junit-jupiter:5.12.1`) |

---

## 2. System Architecture

The application follows a clean 4-layer architecture:

```mermaid
flowchart TD
    UI["GUI Layer (com.clinic.ui)<br/>ClinicMainFrame, DashboardPanel, PatientsPanel, DoctorsPanel, AppointmentsPanel, MedicalRecordsPanel"]
    Patterns["Design Patterns Layer<br/>Singletons: PatientDatabaseManager, AppointmentSchedulingSystem<br/>Factories: DoctorFactory, MedicalRecordFactory<br/>Observer: ClinicObserver | Decorator: MedicalRecordDecorator | Adapter: ExternalLabReportAdapter"]
    RepoIf["Repository Abstractions (ISP + DIP)<br/>PatientRepository, DoctorRepository, AppointmentRepository, MedicalRecordRepository -> ClinicRepository"]
    RepoImpl["Persistence Implementations<br/>PostgresClinicRepository (PostgreSQL JDBC) | InMemoryClinicRepository (Unit Tests)"]
    DB[("PostgreSQL Database<br/>clinic_db")]

    UI --> Patterns
    UI --> RepoIf
    Patterns --> RepoIf
    RepoIf <|.. RepoImpl
    RepoImpl --> DB
```

---

## 3. Package & File Structure

```text
src/main/java/com/clinic/
├── Main.java                                  # Application entry point
├── adapter/
│   ├── ExternalLabReport.java                 # Adaptee (incompatible external lab format)
│   └── ExternalLabReportAdapter.java          # Adapter -> LabResultRecord
├── decorator/
│   ├── MedicalRecordDecorator.java            # Base Decorator wrapping MedicalRecord
│   ├── UrgentRecordDecorator.java             # Adds [URGENT] clinical review banner
│   └── ConfidentialRecordDecorator.java       # Masks summary notes for restricted view
├── factory/
│   ├── DoctorFactory.java                     # Instantiates Doctor subclasses
│   ├── MedicalRecordFactory.java              # Instantiates MedicalRecord subclasses
│   └── MedicalRecordRequest.java              # Parameter carrier for MedicalRecordFactory
├── model/
│   ├── Patient.java                           # Patient entity + age calculation
│   ├── Doctor.java                            # Abstract base doctor + schedule helpers
│   ├── DoctorSpecialization.java              # CARDIOLOGIST, NEUROLOGIST, GENERAL_PRACTITIONER
│   ├── Cardiologist.java
│   ├── Neurologist.java
│   ├── GeneralPractitioner.java
│   ├── Appointment.java                       # Appointment entity
│   ├── AppointmentStatus.java                 # SCHEDULED, COMPLETED, CANCELLED
│   ├── MedicalRecord.java                     # Abstract base medical record
│   ├── MedicalRecordType.java                 # PATIENT_HISTORY, PRESCRIPTION, LAB_RESULT
│   ├── PatientHistoryRecord.java
│   ├── PrescriptionRecord.java
│   └── LabResultRecord.java
├── observer/
│   └── ClinicObserver.java                    # Observer callback interface
├── persistence/
│   ├── PatientRepository.java                 # ISP patient contract
│   ├── DoctorRepository.java                  # ISP doctor contract
│   ├── AppointmentRepository.java             # ISP appointment contract
│   ├── MedicalRecordRepository.java           # ISP medical record contract
│   ├── ClinicRepository.java                  # Composite repository interface
│   ├── DatabaseConnection.java                # Single CONNECTION_STRING + openConnection()
│   ├── PostgresClinicRepository.java          # PostgreSQL JDBC implementation
│   ├── InMemoryClinicRepository.java          # HashMap implementation for unit tests
│   └── SampleDataSeeder.java                  # Seeds initial clinic data when DB is empty
├── singleton/
│   ├── PatientDatabaseManager.java            # Singleton managing patient records
│   └── AppointmentSchedulingSystem.java       # Singleton managing slots & bookings
├── ui/
│   ├── ClinicAppController.java               # Coordinates repositories + notifies observers
│   ├── ClinicMainFrame.java                   # Main window, sidebar, header, CardLayout
│   ├── ThemeManager.java                      # FlatLaf Light/Dark theme setup & toggle (SRP)
│   ├── UiComponents.java                      # Cards, KPI badges, pills, tables, icons
│   ├── DashboardPanel.java                    # Home overview, KPIs, appointments, record feed
│   ├── PatientsPanel.java                     # Patient search and CRUD
│   ├── DoctorsPanel.java                      # Doctor list, specialty creation, slot checker
│   ├── AppointmentsPanel.java                 # Slot booking, reschedule, complete, cancel
│   └── MedicalRecordsPanel.java               # Record viewer, decorators, external lab import
└── util/
    └── ValidationUtils.java                   # Shared requireNonBlank / normalizeOptional helpers
```

---

## 4. Design Patterns Implemented (5 Patterns)

### 4.1 Singleton Pattern (`com.clinic.singleton`)
1. **`PatientDatabaseManager`**
   - Private constructor + `private static PatientDatabaseManager instance` + `public static synchronized PatientDatabaseManager getInstance()`.
   - Ensures all UI screens read and modify patient data through one synchronized coordinator.
2. **`AppointmentSchedulingSystem`**
   - Same `synchronized` Singleton structure.
   - `generateDailySlots(doctor, date)` calculates available times from `startHour`, `endHour`, and `slotMinutes`.
   - `getAvailableSlots(doctorId, date)` excludes active (`SCHEDULED` / `COMPLETED`) appointments.
   - `bookAppointment(...)`, `rescheduleAppointment(...)`, `completeAppointment(...)`, and `cancelAppointment(...)` run under `synchronized` and enforce valid `SCHEDULED` status transitions so two users cannot double-book the same slot.

### 4.2 Factory Pattern (`com.clinic.factory`)
1. **`DoctorFactory`**
   - `createDoctor(DoctorSpecialization, ...)` switches on `DoctorSpecialization` and instantiates `Cardiologist`, `Neurologist`, or `GeneralPractitioner` with specialty defaults (consultation fee, slot length, working hours, diagnostic capabilities).
2. **`MedicalRecordFactory`**
   - `createRecord(MedicalRecordRequest)` switches on `MedicalRecordType` and instantiates `PatientHistoryRecord`, `PrescriptionRecord`, or `LabResultRecord`.
   - Used both when creating records from the GUI and when hydrating SQL rows in `PostgresClinicRepository`.

### 4.3 Observer Pattern (`com.clinic.observer`)
- **Subject:** `ClinicAppController` maintains a `List<ClinicObserver>` with `addObserver(...)`, `removeObserver(...)`, and `notifyObservers()` (iterating over a snapshot copy to avoid concurrent modification).
- **Observers:** `ClinicMainFrame` and all 5 panels (`DashboardPanel`, `PatientsPanel`, `DoctorsPanel`, `AppointmentsPanel`, `MedicalRecordsPanel`) implement `ClinicObserver.onClinicDataChanged()` and register themselves with the controller. Whenever any panel creates, edits, or deletes data, all views refresh automatically.

### 4.4 Decorator Pattern (`com.clinic.decorator`)
- **Base Decorator:** `MedicalRecordDecorator extends MedicalRecord` wraps any `MedicalRecord` instance and delegates ID, metadata, `getRecordType()`, `formatDetails()`, and `getHighlightLine()`.
- **Concrete Decorators:**
  - `UrgentRecordDecorator`: Prepends `[URGENT]` to the highlight line and adds `*** URGENT CLINICAL REVIEW REQUIRED ***` in `formatDetails()`.
  - `ConfidentialRecordDecorator`: Appends `[CONFIDENTIAL]` and masks the summary notes line (`Clinical Notes:`, `Notes:`, or `Interpretation:`) with `[Hidden in confidential view]`.
- In `MedicalRecordsPanel`, toggling **Urgent Flag** and **Confidential View** stacks these decorators dynamically without altering any underlying `MedicalRecord` subclass.

### 4.5 Adapter Pattern (`com.clinic.adapter`)
- **Adaptee:** `ExternalLabReport` simulates an external lab system with incompatible method names (`fetchTestCode()`, `fetchAnalyteName()`, `fetchNumericReading()`, `fetchReportDateText()`, `fetchExternalNotes()`).
- **Adapter:** `ExternalLabReportAdapter extends LabResultRecord` validates and translates `ExternalLabReport` into a standard `LabResultRecord` / `MedicalRecord` so it can be persisted to PostgreSQL and viewed in `MedicalRecordsPanel`.

---

## 5. SOLID Principles Applied (3 Principles)

1. **Single Responsibility Principle (SRP):**
   - `ThemeManager` handles FlatLaf theme setup and toggling independently of `ClinicMainFrame`.
   - `DatabaseConnection` holds only the PostgreSQL connection string and `openConnection()`.
   - Factories isolate object creation, Singletons isolate domain rules, and `ValidationUtils` centralizes input validation.
2. **Interface Segregation Principle (ISP):**
   - Persistence is split into four small, role-specific interfaces: `PatientRepository`, `DoctorRepository`, `AppointmentRepository`, and `MedicalRecordRepository` (united by `ClinicRepository`).
   - `PatientDatabaseManager` depends only on `PatientRepository`; `AppointmentSchedulingSystem` depends only on `PatientRepository`, `DoctorRepository`, and `AppointmentRepository`.
3. **Dependency Inversion Principle (DIP):**
   - High-level Singletons (`PatientDatabaseManager`, `AppointmentSchedulingSystem`) and `ClinicAppController` depend on repository interfaces rather than concrete `PostgresClinicRepository` or `InMemoryClinicRepository` classes, enabling fast offline unit tests alongside live PostgreSQL persistence.

---

## 6. Database Schema (`src/main/resources/db/schema.sql`)

```mermaid
erDiagram
    PATIENTS ||--o{ APPOINTMENTS : books
    DOCTORS ||--o{ APPOINTMENTS : attends
    PATIENTS ||--o{ MEDICAL_RECORDS : owns
    DOCTORS ||--o{ MEDICAL_RECORDS : authors

    PATIENTS {
        bigserial id PK
        varchar full_name
        date date_of_birth
        varchar gender
        varchar phone
        varchar email
        varchar address
        varchar blood_type
        text allergies
    }
    DOCTORS {
        bigserial id PK
        varchar full_name
        varchar specialization
        varchar license_number UK
        varchar phone
        numeric consultation_fee
        varchar working_days
        int start_hour
        int end_hour
        int slot_minutes
    }
    APPOINTMENTS {
        bigserial id PK
        bigint patient_id FK
        bigint doctor_id FK
        date appointment_date
        time time_slot
        varchar status
        varchar reason
        text notes
    }
    MEDICAL_RECORDS {
        bigserial id PK
        bigint patient_id FK
        bigint doctor_id FK
        varchar record_type
        varchar title
        date record_date
        text summary
        varchar diagnosis
        varchar medication_name
        varchar test_name
        boolean is_abnormal
    }
```

- **Slot Double-Booking Protection:** `appointments` enforces a partial unique index `uq_active_doctor_slot` on `(doctor_id, appointment_date, time_slot) WHERE status <> 'CANCELLED'`.
- **Connection Configuration:** Defined in `DatabaseConnection.CONNECTION_STRING` (`src/main/java/com/clinic/persistence/DatabaseConnection.java`).

---

## 7. Graphical User Interface Overview

- **Sidebar Navigation:** Quick switching across **Dashboard**, **Patients**, **Doctors & Schedules**, **Appointments**, and **Medical Records**, plus **Seed Sample Data**, Light/Dark mode toggle, and live PostgreSQL status badge.
- **Top Header Bar:** Global patient search input (navigates directly to filtered Patients) and shortcut action buttons (**Doctor Schedules**, **+ Register Patient**, **+ Book Appointment**).
- **Dashboard (Home):** Today's clinic overview card with live status pills, 4 KPI metric cards, an **Upcoming & Recent Appointments** table with pill status badges, and a **Latest Medical Records** feed.
- **Patients:** Search, register, edit, and delete patient profiles.
- **Doctors & Schedules:** Filter doctors by specialty, create doctors via `DoctorFactory`, and inspect free appointment slots for any date.
- **Appointments:** Select patient + doctor + date to load only unbooked slots, book atomically, mark completed with notes, reschedule, or cancel.
- **Medical Records:** Filter by patient/type, create typed records via `MedicalRecordFactory`, import external labs via `ExternalLabReportAdapter`, and toggle `UrgentRecordDecorator` / `ConfidentialRecordDecorator` previews.

---

## 8. Building, Testing & Running

### Run the Desktop Application
- **Windows Batch (double-click or CLI):**
  ```bat
  run.bat
  ```
- **PowerShell:**
  ```powershell
  .\run.ps1
  ```
- **IntelliJ IDEA:** Open `pom.xml` as a Maven project and run `com.clinic.Main`.

### Run the Test Suite (31 JUnit 5 Tests)
```powershell
.\test.ps1
```

| Test Class | Scope | Tests |
|---|---|---|
| `DoctorFactoryTest` | Specialty instantiation, defaults, custom schedules, validation | 5 |
| `MedicalRecordFactoryTest` | Patient History, Prescription, Lab Result creation & validation | 4 |
| `PatientDatabaseManagerTest` | Singleton identity, CRUD, concurrency, ISP `PatientRepository` injection | 5 |
| `AppointmentSchedulingSystemTest` | Singleton identity, slot generation (including `endHour=24`), status transitions, concurrent race test | 6 |
| `ObserverPatternTest` | Observer registration, notification, safe removal during callback | 2 |
| `DecoratorPatternTest` | Urgent & Confidential decorators, stacking, safe summary masking | 3 |
| `AdapterPatternTest` | `ExternalLabReportAdapter` conversion, validation, repository persistence | 2 |
| `PersistenceSupportTest` | `DatabaseConnection.CONNECTION_STRING` format & idempotent seeding | 2 |
| `PostgresClinicRepositoryIntegrationTest` | Live PostgreSQL 18 CRUD & slot-conflict test | 1 |
| `ClinicAppControllerTest` | Controller repository binding & Singleton synchronization | 1 |
| **Total** | | **31** |