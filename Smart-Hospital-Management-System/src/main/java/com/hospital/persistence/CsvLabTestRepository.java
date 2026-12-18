package com.hospital.persistence;

import com.hospital.clinical.LabTestRequest;
import com.hospital.clinical.LabTestStatus;

import java.nio.file.Path;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public class CsvLabTestRepository
        extends AbstractCsvRepository<LabTestRequest, String> {

    public CsvLabTestRepository(Path filePath) {
        super(filePath);
    }

    @Override
    protected List<String> getHeaders() {
        return Arrays.asList(
                "testId",
                "consultationId",
                "patientId",
                "testName",
                "fee",
                "status",
                "requestedAt"
        );
    }

    @Override
    protected List<String> toRow(LabTestRequest test) {

        return Arrays.asList(
                test.getTestId(),
                test.getConsultationId(),
                test.getPatientId(),
                test.getTestName(),
                test.getFee().toString(),
                test.getStatus().name(),
                test.getRequestedAt().toString()
        );
    }

    @Override
    protected LabTestRequest fromRow(List<String> fields) {

        if (fields.size() != 7) {
            throw new IllegalArgumentException(
                    "Lab test row must have 7 columns");
        }

        return new LabTestRequest(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                fields.get(3),
                new BigDecimal(fields.get(4)),
                LabTestStatus.valueOf(fields.get(5)),
                LocalDateTime.parse(fields.get(6))
        );
    }

    @Override
    protected LabTestRequest copyEntity(LabTestRequest test) {

        return new LabTestRequest(
                test.getTestId(),
                test.getConsultationId(),
                test.getPatientId(),
                test.getTestName(),
                test.getFee(),
                test.getStatus(),
                test.getRequestedAt()
        );
    }
}