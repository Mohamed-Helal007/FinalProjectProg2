package com.hospital.billing;

import java.math.BigDecimal;

public final class ServiceFeeDecorator extends InvoicePriceDecorator {
    private final BigDecimal fee;

    public ServiceFeeDecorator(InvoicePriceCalculator wrapped, BigDecimal fee) {
        super(wrapped);
        if (fee == null || fee.signum() < 0) {
            throw new IllegalArgumentException("Service fee cannot be negative");
        }
        this.fee = fee;
    }

    @Override
    public BigDecimal calculateTotal(BigDecimal subtotal, InvoiceContext context) {
        return wrapped.calculateTotal(subtotal, context).add(fee);
    }
}
