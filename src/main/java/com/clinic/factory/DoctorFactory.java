package com.clinic.factory;

import com.clinic.model.Cardiologist;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.GeneralPractitioner;
import com.clinic.model.Neurologist;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Factory Pattern implementation that instantiates concrete {@link Doctor} subclasses
 * based on {@link DoctorSpecialization}.
 */
public final class DoctorFactory {

    @FunctionalInterface
    private interface DoctorConstructor {
        Doctor create(
                Long id,
                String fullName,
                String licenseNumber,
                String phone,
                BigDecimal fee,
                Set<DayOfWeek> workingDays,
                int startHour,
                int endHour,
                int slotMinutes
        );
    }

    private static final Map<DoctorSpecialization, DoctorConstructor> CONSTRUCTORS = new EnumMap<>(DoctorSpecialization.class);

    static {
        CONSTRUCTORS.put(DoctorSpecialization.CARDIOLOGIST, Cardiologist::new);
        CONSTRUCTORS.put(DoctorSpecialization.NEUROLOGIST, Neurologist::new);
        CONSTRUCTORS.put(DoctorSpecialization.GENERAL_PRACTITIONER, GeneralPractitioner::new);
    }

    private DoctorFactory() {
    }

    /**
     * Creates a doctor using the specialization's default consultation fee and clinic schedule.
     */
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
                specialization,
                id,
                fullName,
                licenseNumber,
                phone,
                specialization.getDefaultFee(),
                specialization.getDefaultWorkingDays(),
                specialization.getDefaultStartHour(),
                specialization.getDefaultEndHour(),
                specialization.getDefaultSlotMinutes()
        );
    }

    /**
     * Creates a doctor with explicit scheduling and fee configuration.
     */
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
        DoctorConstructor constructor = CONSTRUCTORS.get(specialization);
        if (constructor == null) {
            throw new IllegalArgumentException("Unsupported specialization: " + specialization);
        }
        return constructor.create(
                id,
                fullName,
                licenseNumber,
                phone,
                consultationFee,
                workingDays,
                startHour,
                endHour,
                slotMinutes
        );
    }
}

