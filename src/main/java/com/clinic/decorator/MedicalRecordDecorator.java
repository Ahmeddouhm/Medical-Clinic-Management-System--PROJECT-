package com.clinic.decorator;

import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;

import java.util.Objects;

/**
 * Decorator Pattern: base wrapper around any {@link MedicalRecord} that allows
 * adding display/clinical behaviors dynamically without modifying concrete record classes.
 */
public abstract class MedicalRecordDecorator extends MedicalRecord {

    protected final MedicalRecord wrappedRecord;

    protected MedicalRecordDecorator(MedicalRecord wrappedRecord) {
        super(
                requireRecord(wrappedRecord).getId(),
                wrappedRecord.getPatientId(),
                wrappedRecord.getDoctorId(),
                wrappedRecord.getTitle(),
                wrappedRecord.getRecordDate(),
                wrappedRecord.getSummary()
        );
        this.wrappedRecord = wrappedRecord;
    }

    private static MedicalRecord requireRecord(MedicalRecord record) {
        return Objects.requireNonNull(record, "Wrapped medical record cannot be null.");
    }

    @Override
    public Long getId() {
        return wrappedRecord.getId();
    }

    @Override
    public void setId(Long id) {
        wrappedRecord.setId(id);
    }

    @Override
    public MedicalRecordType getRecordType() {
        return wrappedRecord.getRecordType();
    }

    @Override
    public String formatDetails() {
        return wrappedRecord.formatDetails();
    }

    @Override
    public String getHighlightLine() {
        return wrappedRecord.getHighlightLine();
    }
}
