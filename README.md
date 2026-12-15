# PulseCare — Medical Clinic Management System

A simple guide to the Medical Clinic Management System.

## Contents

1. [What is PulseCare?](#what-is-pulsecare)
2. [How it is organized](#how-it-is-organized)
3. [Five design patterns](#five-design-patterns)
4. [Three SOLID principles](#three-solid-principles)
5. [The database](#the-database)
6. [The screens](#the-screens)
7. [Run and test](#run-and-test)

---

## What is PulseCare?

PulseCare is a desktop app that helps a clinic run its day. The staff use it to keep patient files, manage doctors and their working hours, book appointments without clashes, and store medical records such as histories, prescriptions and lab results.

| Part | Technology |
| --- | --- |
| Language | Java 21 |
| Screens | Swing + FlatLaf (light and dark) |
| Database | PostgreSQL via JDBC |
| Build | Maven |
| Tests | JUnit 5 |

---

## How it is organized

The code is split into four layers. Each layer only talks to the one below it, so a change in one place rarely breaks another.

1. **Screens** — Dashboard, Patients, Doctors, Appointments, Medical Records
2. **Patterns & rules** — Singletons, factories, observer, decorators, adapter
3. **Repository interfaces** — Small contracts for patients, doctors, appointments and records
4. **Storage** — PostgreSQL for real use, in-memory for tests

The main folders inside `com.clinic` are `ui` for screens, `model` for data classes, `singleton`, `factory`, `observer`, `decorator` and `adapter` for the patterns, and `persistence` for database code.

---

## Five design patterns

Each pattern solves one small, specific problem in the app.

### Singleton — one shared manager

There is only one `PatientDatabaseManager` and one `AppointmentSchedulingSystem`. Every screen goes through them, and they are synchronized, so two users can never book the same slot.

### Factory — one place to create objects

`DoctorFactory` builds a Cardiologist, Neurologist or General Practitioner with sensible defaults. `MedicalRecordFactory` builds a history, prescription or lab record. It is also used when records are loaded back from the database.

### Observer — screens update themselves

When any screen adds, edits or deletes something, the controller tells all the other screens, and they refresh. No manual reload is needed.

### Decorator — add features without changing records

In the Medical Records screen you can toggle *Urgent* to add a clear warning banner, and *Confidential* to hide the notes. These wrap the original record and can be stacked.

### Adapter — plug in an outside format

An external lab system uses different method names. `ExternalLabReportAdapter` translates its report into a normal lab result so it can be saved and viewed like any other.

---

## Three SOLID principles

These three ideas keep the code clean and easy to test.

- **Single Responsibility.** Each class does one job. `ThemeManager` only handles themes, and `DatabaseConnection` only opens connections.
- **Interface Segregation.** Storage is split into four small interfaces, so a class only depends on what it really uses.
- **Dependency Inversion.** The main logic depends on interfaces, not on PostgreSQL directly. That is why tests can run with an in-memory store.

---

## The database

There are four tables, and they connect in a simple way: a patient has many appointments and many records, and a doctor attends many appointments and writes many records.

| Table | Holds |
| --- | --- |
| `patients` | Name, birth date, contact, blood type, allergies |
| `doctors` | Name, specialty, license, fee, working days and hours, slot length |
| `appointments` | Patient, doctor, date, time slot, status, reason, notes |
| `medical_records` | Patient, doctor, type, title, date, summary and type-specific fields |

Double-booking is blocked twice: once in Java, and again in the database by a unique index on doctor, date and time for every appointment that is not cancelled.

---

## The screens

- **Dashboard.** Today's overview, four key numbers, recent appointments and the latest records.
- **Patients.** Search, register, edit and delete patients.
- **Doctors & Schedules.** Filter by specialty, add doctors, and check free slots for any date.
- **Appointments.** Pick a patient, doctor and date, then book, reschedule, complete or cancel.
- **Medical Records.** Filter, create records, import external labs, and preview the urgent and confidential views.

The sidebar also has a button to load sample data, a light and dark toggle, and a badge showing the database connection.

---

## Run and test

Start the app from the project folder with one of these:

```powershell
run.bat        # Windows
.\run.ps1      # PowerShell
```

Or open `pom.xml` in IntelliJ IDEA and run `com.clinic.Main`. The database address is set in `DatabaseConnection.CONNECTION_STRING`.

To run all 31 tests:

```powershell
.\test.ps1
```

They cover the factories, singletons, observer, decorators, adapter, persistence and the controller, including a concurrency test for appointment booking and one live PostgreSQL test.

> Main Project Documentation (Software Design Document): [`docs/PulseCare — Software Design Document.pdf`](docs/PulseCare%20%E2%80%94%20Software%20Design%20Document.pdf)
