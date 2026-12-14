package com.clinic.adapter;

/**
 * Simulated external laboratory report with incompatible method names and data types
 * (Adaptee in the Adapter Pattern).
 */
public class ExternalLabReport {

    private final String testCode;
    private final String analyteName;
    private final double numericReading;
    private final String unit;
    private final String normalRange;
    private final boolean flagged;
    private final String reportDateText;
    private final String externalNotes;

    public ExternalLabReport(
            String testCode,
            String analyteName,
            double numericReading,
            String unit,
            String normalRange,
            boolean flagged,
            String reportDateText,
            String externalNotes
    ) {
        this.testCode = testCode;
        this.analyteName = analyteName;
        this.numericReading = numericReading;
        this.unit = unit;
        this.normalRange = normalRange;
        this.flagged = flagged;
        this.reportDateText = reportDateText;
        this.externalNotes = externalNotes;
    }

    public String fetchTestCode() {
        return testCode;
    }

    public String fetchAnalyteName() {
        return analyteName;
    }

    public double fetchNumericReading() {
        return numericReading;
    }

    public String fetchUnit() {
        return unit;
    }

    public String fetchNormalRange() {
        return normalRange;
    }

    public boolean isFlagged() {
        return flagged;
    }

    public String fetchReportDateText() {
        return reportDateText;
    }

    public String fetchExternalNotes() {
        return externalNotes;
    }
}

