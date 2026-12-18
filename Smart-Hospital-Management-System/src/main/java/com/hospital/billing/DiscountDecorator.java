package com.hospital.billing;

import java.math.BigDecimal;

public final class DiscountDecorator extends InvoicePriceDecorator {
    private final BigDecimal rate;

    public DiscountDecorator(InvoicePriceCalculator wrapped, BigDecimal rate) {
        super(wrapped);
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Discount rate must be between 0 and 1");
        }
        this.rate = rate;
    }

    @Override
    public BigDecimal calculateTotal(BigDecimal subtotal, InvoiceContext context) {
        BigDecimal amount = wrapped.calculateTotal(subtotal, context);
        return amount.multiply(BigDecimal.ONE.subtract(rate));
    }
}
