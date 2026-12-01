package com.clinic.model;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Set;

/**
 * General Practitioner specialization doctor entity.
 */
public class GeneralPractitioner extends Doctor {

    public GeneralPractitioner(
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
        super(id, fullName, licenseNumber, phone, consultationFee, workingDays, startHour, endHour, slotMinutes);
    }

    @Override
    public DoctorSpecialization getSpecialization() {
        return DoctorSpecialization.GENERAL_PRACTITIONER;
    }
}

