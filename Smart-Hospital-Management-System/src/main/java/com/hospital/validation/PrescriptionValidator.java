package com.hospital.validation;

import com.hospital.clinical.Prescription;
import com.hospital.clinical.PrescriptionItem;
import java.util.HashSet;
import java.util.Set;

public class PrescriptionValidator
        implements Validator<Prescription> {

    @Override
    public ValidationResult validate(Prescription prescription) {

        ValidationResult result = ValidationResult.ok();

        if (prescription == null) {
            result.addError("Prescription cannot be null");
            return result;
        }

        if (isBlank(prescription.getPrescriptionId())) {
            result.addError("Prescription ID is required");
        }

        if (isBlank(prescription.getConsultationId())) {
            result.addError("Consultation ID is required");
        }

        if (isBlank(prescription.getPatientId())) {
            result.addError("Patient ID is required");
        }

        if (isBlank(prescription.getDoctorId())) {
            result.addError("Doctor ID is required");
        }

        if (prescription.getCreatedAt() == null) {
            result.addError("Creation date is required");
        }

        if (prescription.getStatus() == null) {
            result.addError("Prescription status is required");
        }

        if (prescription.getItems() == null ||
                prescription.getItems().isEmpty()) {

            result.addError(
                    "Prescription must contain medication items");

            return result;
        }

        Set<String> medicationIds = new HashSet<>();

        for (PrescriptionItem item : prescription.getItems()) {

            if (item == null) {
                result.addError("Prescription item cannot be null");
                continue;
            }

            if (isBlank(item.getMedicationId())) {
                result.addError("Medication ID is required");
            } else if (!medicationIds.add(item.getMedicationId())) {
                result.addError("Duplicate medication ID");
            }

            if (isBlank(item.getDosage())) {
                result.addError("Dosage is required");
            }

            if (isBlank(item.getFrequency())) {
                result.addError("Frequency is required");
            }

            if (item.getDurationDays() <= 0) {
                result.addError(
                        "Duration must be positive");
            }

            if (item.getPrescribedQty() <= 0) {
                result.addError(
                        "Prescribed quantity must be positive");
            }

            if (item.getDispensedQty() < 0 ||
                    item.getDispensedQty() >
                            item.getPrescribedQty()) {

                result.addError(
                        "Invalid dispensed quantity");
            }
        }

        return result;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}