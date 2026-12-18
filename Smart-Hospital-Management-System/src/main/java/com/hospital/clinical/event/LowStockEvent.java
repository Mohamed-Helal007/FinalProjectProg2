package com.hospital.clinical.event;

import java.time.LocalDateTime;

public final class LowStockEvent implements HospitalEvent {

    private final String medicationId;
    private final String medicationName;
    private final int remainingStock;
    private final int reorderThreshold;
    private final LocalDateTime occurredAt;

    public LowStockEvent(String medicationId,String medicationName,int remainingStock,int reorderThreshold) {
        if (medicationId == null || medicationId.isBlank()) {
            throw new IllegalArgumentException("Medication ID is required");
        }
        if (medicationName == null || medicationName.isBlank()) {
            throw new IllegalArgumentException("Medication name is required");
        }

        if (remainingStock < 0 || reorderThreshold < 0) {
            throw new IllegalArgumentException("Stock values cannot be negative");
        }

        if (remainingStock > reorderThreshold) {
            throw new IllegalArgumentException("Medication is not low on stock");
        }
        this.medicationId = medicationId;
        this.medicationName = medicationName;
        this.remainingStock = remainingStock;
        this.reorderThreshold = reorderThreshold;
        this.occurredAt = LocalDateTime.now();
    }
    public String getMedicationId() {
        return medicationId;
    }
    public String getMedicationName() {
        return medicationName;
    }
    public int getRemainingStock() {
        return remainingStock;
    }
    public int getReorderThreshold() {
        return reorderThreshold;
    }
    @Override
    public String getEventType() {
        return "LOW_STOCK";
    }

    @Override
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    @Override
    public String getSummary() {
        return "Low stock alert: " + medicationName
                + " (" + medicationId + ")"
                + ", remaining: " + remainingStock
                + ", threshold: " + reorderThreshold;
    }
}
