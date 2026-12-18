package com.hospital.clinical;

import com.hospital.core.BaseEntity;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Prescription extends BaseEntity {

    private final String consultationId;
    private final String patientId;
    private final String doctorId;
    private final List<PrescriptionItem> items;
    private PrescriptionStatus status;
    private final LocalDateTime createdAt;

    public Prescription(String prescriptionId,String consultationId,String patientId,String doctorId,List<PrescriptionItem> items,LocalDateTime createdAt) {

        super(prescriptionId);
        if (consultationId == null || consultationId.isBlank()|| patientId == null || patientId.isBlank()|| doctorId == null || doctorId.isBlank()) {
            throw new IllegalArgumentException("Consultation, patient and doctor IDs are required");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Prescription must contain medication items");
        }

        if (createdAt == null) {
            throw new IllegalArgumentException("Creation time is required");
        }

        this.consultationId = consultationId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.items = new ArrayList<>();

        for (PrescriptionItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("Prescription item cannot be null");
            }

            if (findItem(item.getMedicationId()) != null) {
                throw new IllegalArgumentException("Duplicate medication ID");
            }
            this.items.add(copyItem(item));
        }
        this.status = calculateStatus();
        this.createdAt = createdAt;
    }

    private PrescriptionItem copyItem(PrescriptionItem item) {
        return new PrescriptionItem(
                item.getMedicationId(),
                item.getDosage(),
                item.getFrequency(),
                item.getDurationDays(),
                item.getInstructions(),
                item.getPrescribedQty(),
                item.getDispensedQty()
        );
    }

    private PrescriptionItem findItem(String medicationId) {
        for (PrescriptionItem item : items) {
            if (item.getMedicationId().equals(medicationId)) {
                return item;
            }
        }
        return null;
    }

    private PrescriptionStatus calculateStatus() {
        boolean anyDispensed = false;
        boolean allDispensed = true;

        for (PrescriptionItem item : items) {
            if (item.getDispensedQty() > 0) {
                anyDispensed = true;
            }

            if (item.getRemainingQty() > 0) {
                allDispensed = false;
            }
        }

        if (allDispensed) {
            return PrescriptionStatus.DISPENSED;
        }

        if (anyDispensed) {
            return PrescriptionStatus.PARTIALLY_DISPENSED;
        }

        return PrescriptionStatus.PENDING;
    }

    public void recordDispense(String medicationId, int qty) {
        if (status == PrescriptionStatus.CANCELLED|| status == PrescriptionStatus.REJECTED|| status == PrescriptionStatus.DISPENSED) {
            throw new IllegalStateException("Prescription cannot be dispensed");
        }
        PrescriptionItem item = findItem(medicationId);
        if (item == null) {
            throw new IllegalArgumentException("Medication not found in prescription");
        }
        item.dispense(qty);
        status = calculateStatus();
    }

    public void cancel() {
        if (status == PrescriptionStatus.DISPENSED|| status == PrescriptionStatus.REJECTED) {
            throw new IllegalStateException("Cannot cancel this prescription");
        }
        status = PrescriptionStatus.CANCELLED;
    }
    public void reject() {
        if (status != PrescriptionStatus.PENDING) {
            throw new IllegalStateException("Only pending prescriptions can be rejected");
        }
        status = PrescriptionStatus.REJECTED;
    }

    public String getPrescriptionId() {
        return getId();
    }

    public String getConsultationId() {
        return consultationId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public List<PrescriptionItem> getItems() {
        List<PrescriptionItem> copy = new ArrayList<>();

        for (PrescriptionItem item : items) {
            copy.add(copyItem(item));
        }

        return Collections.unmodifiableList(copy);
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}