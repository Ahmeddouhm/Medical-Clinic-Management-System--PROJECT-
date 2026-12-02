package com.clinic.persistence;

import com.clinic.model.MedicalRecord;

import java.util.List;

/**
 * Interface Segregation Principle (ISP): focused contract for medical record persistence only.
 */
public interface MedicalRecordRepository {

    List<MedicalRecord> findAllMedicalRecords();

    List<MedicalRecord> findMedicalRecordsByPatient(Long patientId);

    MedicalRecord saveMedicalRecord(MedicalRecord record);

    void deleteMedicalRecord(Long id);
}

