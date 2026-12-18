package com.hospital.clinical;

import java.util.Map;

public interface PharmacyService {

    DispenseRecord dispensePrescription(
            String prescriptionId,
            String pharmacistId,
            Map<String, Integer> requestedQuantities,
            boolean allowPartial
    );

    void addStock(String medicationId, int quantity);
}