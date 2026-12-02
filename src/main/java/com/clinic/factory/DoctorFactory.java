package com.clinic.factory;

import com.clinic.model.Cardiologist;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.GeneralPractitioner;
import com.clinic.model.Neurologist;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Set;

/**
 * Factory Pattern: instantiates concrete {@link Doctor} subclasses by specialization.
 */
public final class DoctorFactory {

    private DoctorFactory() {
    }

    /** Creates a doctor using the specialization's default fee and clinic schedule. */
    public static Doctor createDoctor(
            DoctorSpecialization specialization,
            Long id,
            String fullName,
            String licenseNumber,
            String phone
    ) {
        if (specialization == null) {
            throw new IllegalArgumentException("Doctor specialization is required.");
        }
        return createDoctor(
                specialization, id, fullName, licenseNumber, phone,
                specialization.getDefaultFee(),
                specialization.getDefaultWorkingDays(),
                specialization.getDefaultStartHour(),
                specialization.getDefaultEndHour(),
                specialization.getDefaultSlotMinutes()
        );
    }

    /** Creates a doctor with explicit fee and working-schedule settings. */
    public static Doctor createDoctor(
            DoctorSpecialization specialization,
            Long id,
            String fullName,
            String licenseNumber,
            String phone,
            BigDecimal consultationFee,
            Set<DayOfWeek> workingDays,
            int startHour,
            int endHour,
            int slotMinutes
    ) {
        if (specialization == null) {
            throw new IllegalArgumentException("Doctor specialization is required.");
        }
        switch (specialization) {
            case CARDIOLOGIST:
                return new Cardiologist(
                        id, fullName, licenseNumber, phone, consultationFee, workingDays, startHour, endHour, slotMinutes);
            case NEUROLOGIST:
                return new Neurologist(
                        id, fullName, licenseNumber, phone, consultationFee, workingDays, startHour, endHour, slotMinutes);
            case GENERAL_PRACTITIONER:
                return new GeneralPractitioner(
                        id, fullName, licenseNumber, phone, consultationFee, workingDays, startHour, endHour, slotMinutes);
            default:
                throw new IllegalArgumentException("Unsupported specialization: " + specialization);
        }
    }
}
