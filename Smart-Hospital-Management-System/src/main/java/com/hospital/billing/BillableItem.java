package com.hospital.billing;

import java.math.BigDecimal;

public interface BillableItem {
    String getItemId();

    String getDescription();

    int getQuantity();

    BigDecimal getUnitPrice();

    BigDecimal getLineTotal();
}
