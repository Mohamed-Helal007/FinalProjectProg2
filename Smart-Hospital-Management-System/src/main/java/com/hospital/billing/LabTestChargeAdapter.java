package com.hospital.billing;

import com.hospital.clinical.LabTestRequest;

import java.math.BigDecimal;
import java.util.Objects;

public final class LabTestChargeAdapter implements BillableItem {
    private final LabTestRequest test;

    public LabTestChargeAdapter(LabTestRequest test) {
        this.test = Objects.requireNonNull(test, "lab test");
    }

    @Override
    public String getItemId() {
        return test.getTestId();
    }

    @Override
    public String getDescription() {
        return test.getTestName();
    }

    @Override
    public int getQuantity() {
        return 1;
    }

    @Override
    public BigDecimal getUnitPrice() {
        return test.getFee();
    }

    @Override
    public BigDecimal getLineTotal() {
        return getUnitPrice().multiply(BigDecimal.valueOf(getQuantity()));
    }
}
