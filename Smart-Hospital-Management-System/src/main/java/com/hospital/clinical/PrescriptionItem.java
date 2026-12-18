package com.hospital.clinical;

public class PrescriptionItem {

    private final String medicationId;
    private final String dosage;
    private final String frequency;
    private final int durationDays;
    private final String instructions;
    private final int prescribedQty;
    private int dispensedQty;

    public PrescriptionItem(String medicationId,String dosage,String frequency,int durationDays,String instructions,int prescribedQty,int dispensedQty) {
        if (medicationId == null || medicationId.isBlank()) {
            throw new IllegalArgumentException("Medication ID is required");
        }
        if (durationDays <= 0 || prescribedQty <= 0) {
            throw new IllegalArgumentException("Duration and prescribed quantity must be positive");
        }
        if (dispensedQty < 0 || dispensedQty > prescribedQty) {
            throw new IllegalArgumentException("Invalid dispensed quantity");
        }
        this.medicationId = medicationId;
        this.dosage = dosage;
        this.frequency = frequency;
        this.durationDays = durationDays;
        this.instructions = instructions;
        this.prescribedQty = prescribedQty;
        this.dispensedQty = dispensedQty;
    }
    public String getMedicationId() {
        return medicationId;
    }
    public String getDosage() {
        return dosage;
    }
    public String getFrequency() {
        return frequency;
    }
    public int getDurationDays() {
        return durationDays;
    }
    public String getInstructions() {
        return instructions;
    }
    public int getPrescribedQty() {
        return prescribedQty;
    }
    public int getDispensedQty() {
        return dispensedQty;
    }
    public int getRemainingQty() {//This calculates how many prescribed units still need to be supplied.
        return prescribedQty - dispensedQty;
    }
    public void dispense(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (qty > getRemainingQty()) {
            throw new IllegalArgumentException("Cannot dispense more than prescribed");
        }
        dispensedQty += qty;
    }
    @Override
    public String toString() {
        return "PrescriptionItem{" +
                "medicationId='" + medicationId + '\'' +
                ", dosage='" + dosage + '\'' +
                ", frequency='" + frequency + '\'' +
                ", durationDays=" + durationDays +
                ", instructions='" + instructions + '\'' +
                ", prescribedQty=" + prescribedQty +
                ", dispensedQty=" + dispensedQty +
                '}';
    }
}