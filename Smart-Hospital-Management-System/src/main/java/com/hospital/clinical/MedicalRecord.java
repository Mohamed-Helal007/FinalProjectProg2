package com.hospital.clinical;

import com.hospital.core.BaseEntity;
import java.time.LocalDateTime;

public class MedicalRecord extends BaseEntity {

    private final String patientId;
    private final String consultationId;
    private final String summary;
    private final LocalDateTime recordedAt;

    public MedicalRecord(String recordId,String patientId,String consultationId,String summary,LocalDateTime recordedAt) {
        super(recordId);
        this.patientId = patientId;
        this.consultationId = consultationId;
        this.summary = summary;
        this.recordedAt = recordedAt;
    }

    public String getRecordId() {
        return getId();
    }

    public String getPatientId() {
        return patientId;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public String getSummary() {
        return summary;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    @Override
    public String toString() {
        return "MedicalRecord{" +
                "recordId='" + getRecordId() + '\'' +
                ", patientId='" + patientId + '\'' +
                ", consultationId='" + consultationId + '\'' +
                ", summary='" + summary + '\'' +
                ", recordedAt=" + recordedAt +
                '}';
    }
}