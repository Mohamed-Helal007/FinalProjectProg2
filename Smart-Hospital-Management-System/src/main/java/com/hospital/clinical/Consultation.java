package com.hospital.clinical;

import com.hospital.core.BaseEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Consultation extends BaseEntity {

    private final String appointmentId;
    private final String patientId;
    private final String doctorId;
    private final String symptoms;
    private final VitalSigns vitals;
    private final String diagnosis;
    private final String clinicalNotes;
    private final List<String> testRequestIds;
    private final String prescriptionId;
    private final LocalDateTime completedAt;

    // Private constructor: objects are created through Builder
    private Consultation(Builder builder) {

        super(builder.consultationId);
        this.appointmentId = builder.appointmentId;
        this.patientId = builder.patientId;
        this.doctorId = builder.doctorId;
        this.symptoms = builder.symptoms;
        this.vitals = builder.vitals;
        this.diagnosis = builder.diagnosis;
        this.clinicalNotes = builder.clinicalNotes;

        this.testRequestIds = Collections.unmodifiableList(
                new ArrayList<>(builder.testRequestIds)
        );

        this.prescriptionId = builder.prescriptionId;
        this.completedAt = builder.completedAt;
    }

    // Getters

    public String getConsultationId() {
        return getId();
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public VitalSigns getVitals() {
        return vitals;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getClinicalNotes() {
        return clinicalNotes;
    }

    public List<String> getTestRequestIds() {
        return testRequestIds;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    // Builder Design Pattern
    public static class Builder {

        private String consultationId;
        private String appointmentId;
        private String patientId;
        private String doctorId;
        private String symptoms;
        private VitalSigns vitals;
        private String diagnosis;
        private String clinicalNotes;

        private List<String> testRequestIds = new ArrayList<>();

        private String prescriptionId;
        private LocalDateTime completedAt;

        public Builder consultationId(String consultationId) {
            this.consultationId = consultationId;
            return this;
        }

        public Builder appointmentId(String appointmentId) {
            this.appointmentId = appointmentId;
            return this;
        }

        public Builder patientId(String patientId) {
            this.patientId = patientId;
            return this;
        }

        public Builder doctorId(String doctorId) {
            this.doctorId = doctorId;
            return this;
        }

        public Builder symptoms(String symptoms) {
            this.symptoms = symptoms;
            return this;
        }

        public Builder vitals(VitalSigns vitals) {
            this.vitals = vitals;
            return this;
        }

        public Builder diagnosis(String diagnosis) {
            this.diagnosis = diagnosis;
            return this;
        }

        public Builder clinicalNotes(String clinicalNotes) {
            this.clinicalNotes = clinicalNotes;
            return this;
        }

        public Builder addTest(String testRequestId) {
            if (testRequestId == null || testRequestId.isBlank()) {
                throw new IllegalArgumentException("Test request ID cannot be empty");
            }
            this.testRequestIds.add(testRequestId);
            return this;
        }

        public Builder testRequestIds(List<String> testRequestIds) {
            if (testRequestIds == null) {
                throw new IllegalArgumentException("Test request list cannot be null");
            }
            this.testRequestIds = new ArrayList<>();
            for (String testId : testRequestIds) {
                addTest(testId);
            }
            return this;
        }

        public Builder prescriptionId(String prescriptionId) {
            this.prescriptionId = prescriptionId;
            return this;
        }
        public Builder completedAt(LocalDateTime completedAt) {
            this.completedAt = completedAt;
            return this;
        }
        public Consultation build() {
            if (consultationId == null || consultationId.isBlank()) {
                throw new IllegalArgumentException("Consultation ID is required" );
            }
            if (patientId == null || patientId.isBlank()) {
                throw new IllegalArgumentException("Patient ID is required");
            }
            if (doctorId == null || doctorId.isBlank()) {
                throw new IllegalArgumentException("Doctor ID is required");
            }

            if (diagnosis == null || diagnosis.isBlank()) {
                throw new IllegalArgumentException("Diagnosis is required");
            }
            return new Consultation(this);
        }
    }
}