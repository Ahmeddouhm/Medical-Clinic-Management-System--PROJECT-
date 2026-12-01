package com.clinic.model;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Set;

/**
 * Cardiologist specialization doctor entity.
 */
public class Cardiologist extends Doctor {

    public Cardiologist(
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
        return DoctorSpecialization.CARDIOLOGIST;
    }
}

