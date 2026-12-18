package com.hospital.billing;

import java.math.BigDecimal;

public interface InvoicePriceCalculator {
    BigDecimal calculateTotal(BigDecimal subtotal, InvoiceContext context);
}
