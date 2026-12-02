package com.clinic.persistence;

import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;

import java.util.List;
import java.util.Optional;

/**
 * Interface Segregation Principle (ISP): focused contract for doctor persistence only.
 */
public interface DoctorRepository {

    List<Doctor> findAllDoctors();

    Optional<Doctor> findDoctorById(Long id);

    List<Doctor> findDoctorsBySpecialization(DoctorSpecialization specialization);

    Doctor saveDoctor(Doctor doctor);

    Doctor updateDoctor(Doctor doctor);

    void deleteDoctor(Long id);
}

