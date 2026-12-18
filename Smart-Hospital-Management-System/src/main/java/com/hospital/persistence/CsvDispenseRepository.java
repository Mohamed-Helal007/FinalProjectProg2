package com.hospital.persistence;

import com.hospital.clinical.DispenseRecord;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CsvDispenseRepository
        extends AbstractCsvRepository<DispenseRecord, String> {

    public CsvDispenseRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return Arrays.asList(
                "dispenseId",
                "prescriptionId",
                "pharmacistId",
                "itemsDispensed",
                "totalCharge",
                "dispensedAt"
        );
    }

    @Override
    protected List<String> toRow(DispenseRecord record) {
        return Arrays.asList(
                record.getDispenseId(),
                record.getPrescriptionId(),
                record.getPharmacistId(),
                serializeItems(record.getDispensedItems()),
                record.getTotalCharge().toString(),
                record.getDispensedAt().toString()
        );
    }

    @Override
    protected DispenseRecord fromRow(List<String> fields) {

        if (fields.size() != 6) {
            throw new IllegalArgumentException(
                    "Dispense record must have 6 columns");
        }

        return new DispenseRecord(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                deserializeItems(fields.get(3)),
                new BigDecimal(fields.get(4)),
                LocalDateTime.parse(fields.get(5))
        );
    }

    private String serializeItems(Map<String, Integer> items) {

        List<String> entries = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : items.entrySet()) {

            String encodedId = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(
                            entry.getKey().getBytes(StandardCharsets.UTF_8)
                    );

            entries.add(encodedId + ":" + entry.getValue());
        }

        return String.join(";", entries);
    }

    private Map<String, Integer> deserializeItems(String data) {

        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException(
                    "Dispensed items cannot be empty");
        }

        Map<String, Integer> items = new LinkedHashMap<>();

        for (String entry : data.split(";", -1)) {

            String[] parts = entry.split(":", -1);

            if (parts.length != 2) {
                throw new IllegalArgumentException(
                        "Invalid dispensed item format");
            }

            String medicationId = new String(
                    Base64.getUrlDecoder().decode(parts[0]),
                    StandardCharsets.UTF_8
            );

            int quantity = Integer.parseInt(parts[1]);

            if (items.putIfAbsent(medicationId, quantity) != null) {
                throw new IllegalArgumentException(
                        "Duplicate medication ID");
            }
        }

        return items;
    }

    @Override
    protected DispenseRecord copyEntity(DispenseRecord record) {
        return fromRow(toRow(record));
    }
}