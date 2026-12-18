package com.hospital.persistence;

import com.hospital.clinical.Prescription;
import com.hospital.clinical.PrescriptionItem;
import com.hospital.clinical.PrescriptionStatus;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

public class CsvPrescriptionRepository
        extends AbstractCsvRepository<Prescription, String> {

    public CsvPrescriptionRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return Arrays.asList(
                "prescriptionId",
                "consultationId",
                "patientId",
                "doctorId",
                "itemsSerialized",
                "status",
                "createdAt"
        );
    }

    @Override
    protected List<String> toRow(Prescription p) {
        return Arrays.asList(
                p.getPrescriptionId(),
                p.getConsultationId(),
                p.getPatientId(),
                p.getDoctorId(),
                serializeItems(p.getItems()),
                p.getStatus().name(),
                p.getCreatedAt().toString()
        );
    }

    @Override
    protected Prescription fromRow(List<String> fields) {

        if (fields.size() != 7) {
            throw new IllegalArgumentException(
                    "Prescription row must have 7 columns");
        }

        Prescription prescription = new Prescription(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                fields.get(3),
                deserializeItems(fields.get(4)),
                LocalDateTime.parse(fields.get(6))
        );

        PrescriptionStatus savedStatus =
                PrescriptionStatus.valueOf(fields.get(5));

        if (savedStatus == PrescriptionStatus.CANCELLED) {
            prescription.cancel();
        } else if (savedStatus == PrescriptionStatus.REJECTED) {
            prescription.reject();
        }

        if (prescription.getStatus() != savedStatus) {
            throw new IllegalArgumentException(
                    "Inconsistent prescription status");
        }

        return prescription;
    }

    private String serializeItems(List<PrescriptionItem> items) {
        List<String> rows = new ArrayList<>();

        for (PrescriptionItem item : items) {

            rows.add(String.join("|",
                    encode(item.getMedicationId()),
                    encode(item.getDosage()),
                    encode(item.getFrequency()),
                    String.valueOf(item.getDurationDays()),
                    encode(item.getInstructions()),
                    String.valueOf(item.getPrescribedQty()),
                    String.valueOf(item.getDispensedQty())
            ));
        }

        return String.join(";", rows);
    }

    private List<PrescriptionItem> deserializeItems(String data) {

        List<PrescriptionItem> items = new ArrayList<>();

        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException(
                    "Prescription items are missing");
        }

        for (String row : data.split(";", -1)) {

            String[] fields = row.split("\\|", -1);

            if (fields.length != 7) {
                throw new IllegalArgumentException(
                        "Invalid prescription item format");
            }

            items.add(new PrescriptionItem(
                    decode(fields[0]),
                    decode(fields[1]),
                    decode(fields[2]),
                    Integer.parseInt(fields[3]),
                    decode(fields[4]),
                    Integer.parseInt(fields[5]),
                    Integer.parseInt(fields[6])
            ));
        }

        return items;
    }

    private String encode(String value) {

        if (value == null) {
            return "~";
        }

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    private String decode(String value) {

        if (value.equals("~")) {
            return null;
        }

        return new String(
                Base64.getUrlDecoder().decode(value),
                StandardCharsets.UTF_8
        );
    }

    @Override
    protected Prescription copyEntity(Prescription prescription) {
        return fromRow(toRow(prescription));
    }
}