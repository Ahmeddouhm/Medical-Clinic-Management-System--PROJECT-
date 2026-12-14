package com.clinic.decorator;

import com.clinic.model.MedicalRecord;

/**
 * Decorator Pattern: marks a {@link MedicalRecord} as confidential and hides summary notes.
 */
public class ConfidentialRecordDecorator extends MedicalRecordDecorator {

    public ConfidentialRecordDecorator(MedicalRecord wrappedRecord) {
        super(wrappedRecord);
    }

    @Override
    public String getHighlightLine() {
        return wrappedRecord.getHighlightLine() + " [CONFIDENTIAL]";
    }

    @Override
    public String formatDetails() {
        String details = wrappedRecord.formatDetails();
        String[] lines = details.split("\n");
        StringBuilder masked = new StringBuilder();
        for (String line : lines) {
            if (line.startsWith("Clinical Notes:")
                    || line.startsWith("Notes:")
                    || line.startsWith("Interpretation:")) {
                String label = line.substring(0, line.indexOf(':') + 1);
                masked.append(label).append(" [Hidden in confidential view]\n");
                break;
            }
            masked.append(line).append('\n');
        }
        return "[CONFIDENTIAL - RESTRICTED ACCESS]\n" + masked.toString().trim();
    }
}
