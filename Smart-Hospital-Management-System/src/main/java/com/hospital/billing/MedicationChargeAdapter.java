package com.hospital.billing;

import com.hospital.clinical.DispenseRecord;

import java.math.BigDecimal;
import java.util.*;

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
        Map<String, Integer> items = dispense.getDispensedItems();
        if (items != null) {
            for (Integer qty : items.values()) {
                if (qty != null) {
                    quantity += qty;
                }
            }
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
