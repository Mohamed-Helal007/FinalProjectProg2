package com.hospital.validation;

import com.hospital.clinical.Consultation;
import com.hospital.clinical.VitalSigns;

public class ConsultationValidator
        implements Validator<Consultation> {

    @Override
    public ValidationResult validate(Consultation consultation) {

        ValidationResult result = ValidationResult.ok();

        if (consultation == null) {
            result.addError("Consultation", "Cannot be null");
            return result;
        }

        if (isBlank(consultation.getConsultationId())) {
            result.addError("consultationId", "ID is required");
        }

        if (isBlank(consultation.getAppointmentId())) {
            result.addError("appointmentId", "ID is required");
        }

        if (isBlank(consultation.getPatientId())) {
            result.addError("patientId", "ID is required");
        }

        if (isBlank(consultation.getDoctorId())) {
            result.addError("doctorId", "ID is required");
        }

        if (isBlank(consultation.getDiagnosis())) {
            result.addError("diagnosis", "Diagnosis is required");
        }

        VitalSigns vitals = consultation.getVitals();

        if (vitals != null) {

            if (isBlank(vitals.getBloodPressure())) {
                result.addError(
                        "bloodPressure",
                        "Blood pressure is required");
            }

            if (vitals.getHeartRateBpm() <= 0) {
                result.addError(
                        "heartRateBpm",
                        "Heart rate must be positive");
            }

            if (!Double.isFinite(vitals.getTemperatureCelsius())) {
                result.addError(
                        "temperatureCelsius",
                        "Temperature must be a finite number");
            }

            if (vitals.getOxygenSaturation() < 0
                    || vitals.getOxygenSaturation() > 100) {
                result.addError(
                        "oxygenSaturation",
                        "Must be between 0 and 100");
            }
        }

        if (consultation.getTestRequestIds() != null) {
            for (String testId : consultation.getTestRequestIds()) {

                if (isBlank(testId)) {
                    result.addError(
                            "testRequestIds",
                            "Test ID cannot be empty");
                }
            }
        }

        return result;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}