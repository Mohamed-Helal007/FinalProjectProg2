package com.hospital.billing;

import java.math.BigDecimal;

public class InvoiceContext {
    private final String patientId;
    private final boolean insured;
    private final BigDecimal coverageRate;

    public InvoiceContext(String patientId, boolean insured, BigDecimal coverageRate) {
        this.patientId = patientId;
        this.insured = insured;
        this.coverageRate = coverageRate;
    }

    public String getPatientId() {
        return patientId;
    }

    public boolean isInsured() {
        return insured;
    }

    public BigDecimal getCoverageRate() {
        return coverageRate;
    }
}
