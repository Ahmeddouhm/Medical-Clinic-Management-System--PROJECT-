package com.clinic.persistence;

import com.clinic.factory.DoctorFactory;
import com.clinic.factory.MedicalRecordFactory;
import com.clinic.factory.MedicalRecordRequest;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.Patient;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Seeds initial realistic clinic records when a repository is empty,
 * without mutating global Singleton bindings.
 */
public final class SampleDataSeeder {

    private SampleDataSeeder() {
    }

    /**
     * Populates sample doctors, patients, appointments, and medical records only if none exist yet.
     *
     * @return {@code true} if sample data was inserted, {@code false} if data already existed
     */
    public static boolean seedIfEmpty(ClinicRepository repository) {
        if (!repository.findAllDoctors().isEmpty() || !repository.findAllPatients().isEmpty()) {
            return false;
        }

        Doctor d1 = repository.saveDoctor(DoctorFactory.createDoctor(
                DoctorSpecialization.CARDIOLOGIST,
                null,
                "Dr. Layla Hassan",
                "EG-CARD-1042",
                "01012345678"
        ));
        Doctor d2 = repository.saveDoctor(DoctorFactory.createDoctor(
                DoctorSpecialization.NEUROLOGIST,
                null,
                "Dr. Omar Farouk",
                "EG-NEUR-2088",
                "01098765432"
        ));
        Doctor d3 = repository.saveDoctor(DoctorFactory.createDoctor(
                DoctorSpecialization.GENERAL_PRACTITIONER,
                null,
                "Dr. Mona Adel",
                "EG-GP-3105",
                "01122334455"
        ));

        Patient p1 = repository.savePatient(new Patient(
                null,
                "Ahmed Mahmoud",
                LocalDate.of(1989, 3, 18),
                "Male",
                "01055112233",
                "ahmed.m@example.com",
                "Nasr City, Cairo",
                "A+",
                "Penicillin"
        ));
        Patient p2 = repository.savePatient(new Patient(
                null,
                "Nourhan Sami",
                LocalDate.of(1996, 11, 4),
                "Female",
                "01144223311",
                "nourhan.s@example.com",
                "Dokki, Giza",
                "O+",
                "None"
        ));
        Patient p3 = repository.savePatient(new Patient(
                null,
                "Tarek El-Sayed",
                LocalDate.of(1975, 7, 25),
                "Male",
                "01277889900",
                "tarek.e@example.com",
                "Smouha, Alexandria",
                "B-",
                "Sulfa drugs"
        ));

        seedAppointment(repository, p1, d1, "Routine ECG & BP follow-up");
        seedAppointment(repository, p2, d2, "Recurring migraine evaluation");
        seedAppointment(repository, p3, d3, "Annual physical checkup");

        repository.saveMedicalRecord(MedicalRecordFactory.createRecord(
                MedicalRecordRequest.builder()
                        .patientId(p1.getId())
                        .doctorId(d1.getId())
                        .recordType(MedicalRecordType.PATIENT_HISTORY)
                        .title("Baseline Cardiovascular Assessment")
                        .recordDate(LocalDate.now().minusDays(14))
                        .summary("Mild stage-1 hypertension managed with lifestyle and low-dose ACE inhibitor.")
                        .diagnosis("Essential Hypertension (Stage 1)")
                        .pastConditions("Seasonal asthma (childhood)")
                        .familyHistory("Father: hypertension")
                        .build()
        ));

        repository.saveMedicalRecord(MedicalRecordFactory.createRecord(
                MedicalRecordRequest.builder()
                        .patientId(p2.getId())
                        .doctorId(d2.getId())
                        .recordType(MedicalRecordType.PRESCRIPTION)
                        .title("Acute Migraine Prophylaxis")
                        .recordDate(LocalDate.now().minusDays(5))
                        .summary("Start low-dose beta-blocker prophylaxis; monitor headache diary.")
                        .medicationName("Propranolol")
                        .dosage("40 mg")
                        .frequency("Twice daily")
                        .durationDays(30)
                        .instructions("Take with meals; avoid abrupt discontinuation.")
                        .build()
        ));

        repository.saveMedicalRecord(MedicalRecordFactory.createRecord(
                MedicalRecordRequest.builder()
                        .patientId(p3.getId())
                        .doctorId(d3.getId())
                        .recordType(MedicalRecordType.LAB_RESULT)
                        .title("Comprehensive Metabolic & Lipid Panel")
                        .recordDate(LocalDate.now().minusDays(2))
                        .summary("LDL mildly elevated above target; dietary counseling advised.")
                        .testName("LDL Cholesterol")
                        .testValue("154")
                        .unit("mg/dL")
                        .referenceRange("< 100 mg/dL")
                        .abnormal(true)
                        .build()
        ));

        return true;
    }

    private static void seedAppointment(ClinicRepository repository, Patient patient, Doctor doctor, String reason) {
        LocalDate date = nextWorkingDate(doctor, LocalDate.now());
        LocalTime firstSlot = LocalTime.of(doctor.getStartHour(), 0);
        repository.bookAppointmentAtomically(new Appointment(
                null,
                patient.getId(),
                doctor.getId(),
                date,
                firstSlot,
                AppointmentStatus.SCHEDULED,
                reason,
                ""
        ));
    }

    private static LocalDate nextWorkingDate(Doctor doctor, LocalDate from) {
        LocalDate cursor = from;
        for (int i = 0; i < 7; i++) {
            DayOfWeek dow = cursor.getDayOfWeek();
            if (doctor.worksOn(dow)) {
                return cursor;
            }
            cursor = cursor.plusDays(1);
        }
        return from.with(TemporalAdjusters.next(doctor.getWorkingDays().iterator().next()));
    }
}
