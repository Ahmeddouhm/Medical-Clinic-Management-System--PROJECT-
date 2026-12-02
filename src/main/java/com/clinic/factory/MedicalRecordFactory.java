package com.clinic.factory;

import com.clinic.model.LabResultRecord;
import com.clinic.model.MedicalRecord;
import com.clinic.model.PatientHistoryRecord;
import com.clinic.model.PrescriptionRecord;

/**
 * Factory Pattern: instantiates concrete {@link MedicalRecord} subtypes by record type.
 */
public final class MedicalRecordFactory {

    private MedicalRecordFactory() {
    }

    /** Creates a Patient History, Prescription, or Lab Result record from {@code req}. */
    public static MedicalRecord createRecord(MedicalRecordRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Medical record request cannot be null.");
        }
        if (req.getRecordType() == null) {
            throw new IllegalArgumentException("Medical record type is required.");
        }
        switch (req.getRecordType()) {
            case PATIENT_HISTORY:
                return new PatientHistoryRecord(
                        req.getId(), req.getPatientId(), req.getDoctorId(),
                        req.getTitle(), req.getRecordDate(), req.getSummary(),
                        req.getDiagnosis(), req.getPastConditions(), req.getFamilyHistory()
                );
            case PRESCRIPTION:
                return new PrescriptionRecord(
                        req.getId(), req.getPatientId(), req.getDoctorId(),
                        req.getTitle(), req.getRecordDate(), req.getSummary(),
                        req.getMedicationName(), req.getDosage(), req.getFrequency(),
                        req.getDurationDays(), req.getInstructions()
                );
            case LAB_RESULT:
                return new LabResultRecord(
                        req.getId(), req.getPatientId(), req.getDoctorId(),
                        req.getTitle(), req.getRecordDate(), req.getSummary(),
                        req.getTestName(), req.getTestValue(), req.getUnit(),
                        req.getReferenceRange(), req.isAbnormal()
                );
            default:
                throw new IllegalArgumentException("Unsupported record type: " + req.getRecordType());
        }
    }
}
