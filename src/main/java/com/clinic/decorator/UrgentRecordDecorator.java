package com.clinic.decorator;

import com.clinic.model.MedicalRecord;

/**
 * Decorator Pattern: highlights a {@link MedicalRecord} as requiring urgent clinical review.
 */
public class UrgentRecordDecorator extends MedicalRecordDecorator {

    public UrgentRecordDecorator(MedicalRecord wrappedRecord) {
        super(wrappedRecord);
    }

    @Override
    public String getHighlightLine() {
        return "[URGENT] " + wrappedRecord.getHighlightLine();
    }

    @Override
    public String formatDetails() {
        return "*** URGENT CLINICAL REVIEW REQUIRED ***\n\n" + wrappedRecord.formatDetails();
    }
}

