package com.hospital.clinical;

import com.hospital.core.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class DispenseRecord extends BaseEntity {

    private final String prescriptionId;
    private final String pharmacistId;
    private final Map<String, Integer> dispensedItems;
    private final BigDecimal totalCharge;
    private final LocalDateTime dispensedAt;

    public DispenseRecord(String dispenseId,String prescriptionId,String pharmacistId,Map<String, Integer> dispensedItems,BigDecimal totalCharge,LocalDateTime dispensedAt) {

        super(dispenseId);
        if (prescriptionId == null || prescriptionId.isBlank()) {
            throw new IllegalArgumentException("Prescription ID is required");
        }
        if (pharmacistId == null || pharmacistId.isBlank()) {
            throw new IllegalArgumentException("Pharmacist ID is required");
        }

        if (dispensedItems == null || dispensedItems.isEmpty()) {
            throw new IllegalArgumentException("Dispensed items cannot be empty");
        }
        for (Map.Entry<String, Integer> entry
                : dispensedItems.entrySet()) {

            if (entry.getKey() == null|| entry.getKey().isBlank()|| entry.getValue() == null|| entry.getValue() <= 0) {
                throw new IllegalArgumentException("Invalid medication ID or quantity");
            }
        }

        if (totalCharge == null|| totalCharge.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Total charge cannot be negative");
        }
        if (dispensedAt == null) {
            throw new IllegalArgumentException("Dispensing time is required");
        }
        this.prescriptionId = prescriptionId;
        this.pharmacistId = pharmacistId;
        this.dispensedItems = Collections.unmodifiableMap(new LinkedHashMap<>(dispensedItems));
        this.totalCharge = totalCharge;
        this.dispensedAt = dispensedAt;
    }

    public String getDispenseId() {
        return getId();
    }
    public String getPrescriptionId() {
        return prescriptionId;
    }
    public String getPharmacistId() {
        return pharmacistId;
    }
    public Map<String, Integer> getDispensedItems() {
        return dispensedItems;
    }
    public BigDecimal getTotalCharge() {
        return totalCharge;
    }
    public LocalDateTime getDispensedAt() {
        return dispensedAt;
    }
    @Override
    public String toString() {
        return "DispenseRecord{" +
                "dispenseId='" + getDispenseId() + '\'' +
                ", prescriptionId='" + prescriptionId + '\'' +
                ", pharmacistId='" + pharmacistId + '\'' +
                ", dispensedItems=" + dispensedItems +
                ", totalCharge=" + totalCharge +
                ", dispensedAt=" + dispensedAt +
                '}';
    }
}