package com.hospital.patient;

import java.util.List;

public interface PatientHistoryProvider {

    PatientHistoryProvider EMPTY = new PatientHistoryProvider() {
        @Override
        public List<String> getMedicalHistorySummaries(String patientId) {
            return List.of();
        }

        @Override
        public List<String> getAppointmentSummaries(String patientId) {
            return List.of();
        }

        @Override
        public List<String> getInvoiceSummaries(String patientId) {
            return List.of();
        }
    };

    List<String> getMedicalHistorySummaries(String patientId);

    List<String> getAppointmentSummaries(String patientId);

    List<String> getInvoiceSummaries(String patientId);
}
