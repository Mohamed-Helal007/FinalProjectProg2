package com.hospital.billing;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class InvoicePriceDecorator implements InvoicePriceCalculator {
    protected final InvoicePriceCalculator wrapped;

    protected InvoicePriceDecorator(InvoicePriceCalculator wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped calculator");
    }

    @Override
    public BigDecimal calculateTotal(BigDecimal subtotal, InvoiceContext context) {
        return wrapped.calculateTotal(subtotal, context);
    }
}
