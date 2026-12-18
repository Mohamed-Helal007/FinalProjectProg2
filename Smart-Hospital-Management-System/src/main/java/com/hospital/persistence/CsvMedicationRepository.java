package com.hospital.persistence;

import com.hospital.clinical.Medication;

import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public class CsvMedicationRepository
        extends AbstractCsvRepository<Medication, String> {

    public CsvMedicationRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return Arrays.asList(
                "medicationId",
                "name",
                "category",
                "stockQty",
                "reorderThreshold",
                "unitPrice"
        );
    }

    @Override
    protected List<String> toRow(Medication med) {

        return Arrays.asList(
                med.getMedicationId(),
                med.getName(),
                med.getCategory() == null ? "" : med.getCategory(),
                String.valueOf(med.getStockQty()),
                String.valueOf(med.getReorderThreshold()),
                med.getUnitPrice().toString()
        );
    }

    @Override
    protected Medication fromRow(List<String> fields) {

        if (fields.size() != 6) {
            throw new IllegalArgumentException(
                    "Medication row must have 6 columns");
        }

        return new Medication(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                Integer.parseInt(fields.get(3)),
                Integer.parseInt(fields.get(4)),
                new BigDecimal(fields.get(5))
        );
    }

    @Override
    protected Medication copyEntity(Medication med) {

        return new Medication(
                med.getMedicationId(),
                med.getName(),
                med.getCategory(),
                med.getStockQty(),
                med.getReorderThreshold(),
                med.getUnitPrice()
        );
    }
}