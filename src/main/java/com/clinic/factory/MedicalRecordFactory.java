package com.clinic.factory;

import com.clinic.model.LabResultRecord;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.PatientHistoryRecord;
import com.clinic.model.PrescriptionRecord;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Factory Pattern implementation that instantiates concrete {@link MedicalRecord} subtypes
 * based on {@link MedicalRecordType}.
 */
public final class MedicalRecordFactory {

    private static final Map<MedicalRecordType, Function<MedicalRecordRequest, MedicalRecord>> CREATORS =
            new EnumMap<>(MedicalRecordType.class);

    static {
        CREATORS.put(MedicalRecordType.PATIENT_HISTORY, req -> new PatientHistoryRecord(
                req.getId(),
                req.getPatientId(),
                req.getDoctorId(),
                req.getTitle(),
                req.getRecordDate(),
                req.getSummary(),
                req.getDiagnosis(),
                req.getPastConditions(),
                req.getFamilyHistory()
        ));
        CREATORS.put(MedicalRecordType.PRESCRIPTION, req -> new PrescriptionRecord(
                req.getId(),
                req.getPatientId(),
                req.getDoctorId(),
                req.getTitle(),
                req.getRecordDate(),
                req.getSummary(),
                req.getMedicationName(),
                req.getDosage(),
                req.getFrequency(),
                req.getDurationDays(),
                req.getInstructions()
        ));
        CREATORS.put(MedicalRecordType.LAB_RESULT, req -> new LabResultRecord(
                req.getId(),
                req.getPatientId(),
                req.getDoctorId(),
                req.getTitle(),
                req.getRecordDate(),
                req.getSummary(),
                req.getTestName(),
                req.getTestValue(),
                req.getUnit(),
                req.getReferenceRange(),
                req.isAbnormal()
        ));
    }

    private MedicalRecordFactory() {
    }

    /**
     * Instantiates the concrete {@link MedicalRecord} subtype matching {@code request.getRecordType()}.
     */
    public static MedicalRecord createRecord(MedicalRecordRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Medical record request cannot be null.");
        }
        if (request.getRecordType() == null) {
            throw new IllegalArgumentException("Medical record type is required.");
        }
        Function<MedicalRecordRequest, MedicalRecord> creator = CREATORS.get(request.getRecordType());
        if (creator == null) {
            throw new IllegalArgumentException("Unsupported medical record type: " + request.getRecordType());
        }
        return creator.apply(request);
    }
}

