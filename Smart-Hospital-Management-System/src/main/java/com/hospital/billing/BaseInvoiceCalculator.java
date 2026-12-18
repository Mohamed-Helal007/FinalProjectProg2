package com.hospital.billing;

import java.math.BigDecimal;

public final class BaseInvoiceCalculator implements InvoicePriceCalculator {
    @Override
    public BigDecimal calculateTotal(BigDecimal subtotal, InvoiceContext context) {
        return subtotal;
    }
}
