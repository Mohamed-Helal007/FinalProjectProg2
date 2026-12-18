package com.hospital.clinical;

import com.hospital.core.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LabTestRequest extends BaseEntity {

    private final String consultationId;
    private final String patientId;
    private final String testName;
    private final BigDecimal fee;
    private LabTestStatus status;
    private final LocalDateTime requestedAt;

    public LabTestRequest(String testId,String consultationId,String patientId,String testName,BigDecimal fee,LabTestStatus status,LocalDateTime requestedAt) {
        super(testId);
        this.consultationId = consultationId;
        this.patientId = patientId;
        this.testName = testName;
        this.fee = fee;
        this.status = java.util.Objects.requireNonNull(status);
        this.requestedAt = requestedAt;
    }
    public String getTestId() {
        return getId();
    }
    public String getConsultationId() {
        return consultationId;
    }
    public String getPatientId() {
        return patientId;
    }
    public String getTestName() {
        return testName;
    }
    public BigDecimal getFee() {
        return fee;
    }
    public LabTestStatus getStatus() {
        return status;
    }
    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }
    public void setStatus(LabTestStatus status) {
        this.status = java.util.Objects.requireNonNull(status);
    }
    @Override
    public String toString() {
        return "LabTestRequest{" +
                "testId='" + getTestId() + '\'' +
                ", consultationId='" + consultationId + '\'' +
                ", patientId='" + patientId + '\'' +
                ", testName='" + testName + '\'' +
                ", fee=" + fee +
                ", status='" + status + '\'' +
                ", requestedAt=" + requestedAt +
                '}';
    }
}