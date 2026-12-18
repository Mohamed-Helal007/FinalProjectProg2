package com.hospital.billing;

import java.math.BigDecimal;

public final class InsuranceCoverageDecorator extends InvoicePriceDecorator {
    private final BigDecimal coverageRate;

    public InsuranceCoverageDecorator(InvoicePriceCalculator wrapped, BigDecimal coverageRate) {
        super(wrapped);
        if (coverageRate == null || coverageRate.signum() < 0 || coverageRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Coverage rate must be between 0 and 1");
        }
        this.coverageRate = coverageRate;
    }

    @Override
    public BigDecimal calculateTotal(BigDecimal subtotal, InvoiceContext context) {
        BigDecimal amount = wrapped.calculateTotal(subtotal, context);
        if (context == null || !context.isInsured()) {
            return amount;
        }
        BigDecimal rate = context.getCoverageRate() == null ? coverageRate : context.getCoverageRate();
        return amount.multiply(BigDecimal.ONE.subtract(rate));
    }
}
