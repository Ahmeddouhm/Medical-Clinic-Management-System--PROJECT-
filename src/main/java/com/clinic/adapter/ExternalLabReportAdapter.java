package com.clinic.adapter;

import com.clinic.model.LabResultRecord;
import com.clinic.util.ValidationUtils;

import java.time.LocalDate;

/**
 * Adapter Pattern: adapts an incompatible {@link ExternalLabReport} into a clinic
 * {@link LabResultRecord} so it can be stored in PostgreSQL and displayed in the GUI.
 */
public class ExternalLabReportAdapter extends LabResultRecord {

    public ExternalLabReportAdapter(Long patientId, Long doctorId, ExternalLabReport report) {
        super(
                null,
                patientId,
                doctorId,
                buildTitle(validateReport(report)),
                LocalDate.parse(ValidationUtils.requireNonBlank(report.fetchReportDateText(), "Report date")),
                report.fetchExternalNotes(),
                report.fetchAnalyteName(),
                String.valueOf(report.fetchNumericReading()),
                report.fetchUnit(),
                report.fetchNormalRange(),
                report.isFlagged()
        );
    }

    private static ExternalLabReport validateReport(ExternalLabReport report) {
        if (report == null) {
            throw new IllegalArgumentException("External lab report cannot be null.");
        }
        return report;
    }

    private static String buildTitle(ExternalLabReport report) {
        String code = ValidationUtils.requireNonBlank(report.fetchTestCode(), "External test code");
        String analyte = ValidationUtils.requireNonBlank(report.fetchAnalyteName(), "Analyte name");
        return "External Lab [" + code + "]: " + analyte;
    }
}
