package com.clinic.model;

import com.clinic.util.ValidationUtils;

import java.time.LocalDate;
import java.time.Period;

/**
 * Domain entity representing a clinic patient.
 */
public class Patient {

    private Long id;
    private String fullName;
    private LocalDate dateOfBirth;
    private String gender;
    private String phone;
    private String email;
    private String address;
    private String bloodType;
    private String allergies;

    public Patient(
            Long id,
            String fullName,
            LocalDate dateOfBirth,
            String gender,
            String phone,
            String email,
            String address,
            String bloodType,
            String allergies
    ) {
        this.id = id;
        this.fullName = ValidationUtils.requireNonBlank(fullName, "Patient full name");
        if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth is required and cannot be in the future.");
        }
        this.dateOfBirth = dateOfBirth;
        this.gender = ValidationUtils.requireNonBlank(gender, "Gender");
        this.phone = ValidationUtils.requireNonBlank(phone, "Phone");
        this.email = ValidationUtils.normalizeOptional(email);
        this.address = ValidationUtils.normalizeOptional(address);
        this.bloodType = ValidationUtils.normalizeOptional(bloodType);
        this.allergies = ValidationUtils.normalizeOptional(allergies);
    }

    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public String getBloodType() {
        return bloodType;
    }

    public String getAllergies() {
        return allergies;
    }

    @Override
    public String toString() {
        return fullName + " (" + phone + ")";
    }
}

