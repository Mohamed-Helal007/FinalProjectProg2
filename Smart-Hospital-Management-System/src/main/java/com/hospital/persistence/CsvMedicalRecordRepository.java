package com.hospital.persistence;

import com.hospital.clinical.MedicalRecord;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public class CsvMedicalRecordRepository
        extends AbstractCsvRepository<MedicalRecord, String> {

    public CsvMedicalRecordRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return Arrays.asList(
                "recordId",
                "patientId",
                "consultationId",
                "summary",
                "recordedAt"
        );
    }

    @Override
    protected List<String> toRow(MedicalRecord record) {

        return Arrays.asList(
                record.getRecordId(),
                record.getPatientId(),
                record.getConsultationId(),
                record.getSummary() == null
                        ? "" : record.getSummary(),
                record.getRecordedAt().toString()
        );
    }

    @Override
    protected MedicalRecord fromRow(List<String> fields) {

        if (fields.size() != 5) {
            throw new IllegalArgumentException(
                    "Medical record must have 5 columns");
        }

        return new MedicalRecord(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                fields.get(3),
                LocalDateTime.parse(fields.get(4))
        );
    }
}