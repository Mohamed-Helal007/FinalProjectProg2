package com.hospital.billing;

import com.hospital.clinical.DispenseRecord;
import com.hospital.clinical.PrescriptionItem;

import java.math.BigDecimal;
import java.util.Objects;

public final class MedicationChargeAdapter implements BillableItem {
    private final DispenseRecord dispense;

    public MedicationChargeAdapter(DispenseRecord dispense) {
        this.dispense = Objects.requireNonNull(dispense, "dispense record");
    }

    @Override
    public String getItemId() {
        return dispense.getDispenseId();
    }

    @Override
    public String getDescription() {
        return "Medication dispense - " + dispense.getDispenseId();
    }

    @Override
    public int getQuantity() {
        int quantity = 0;
        for (PrescriptionItem item : dispense.getDispensedItems()) {
            quantity += item.getDispensedQty();
        }
        return quantity;
    }

    @Override
    public BigDecimal getUnitPrice() {
        return dispense.getTotalCharge();
    }

    @Override
    public BigDecimal getLineTotal() {
        return dispense.getTotalCharge();
    }
}
