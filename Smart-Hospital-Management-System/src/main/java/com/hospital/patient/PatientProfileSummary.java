package com.hospital.patient;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class PatientProfileSummary {

    private final Patient patient;
    private final List<String> medicalHistorySummaries;
    private final List<String> appointmentSummaries;
    private final List<String> invoiceSummaries;

    public PatientProfileSummary(Patient patient,
                                 List<String> medicalHistorySummaries,
                                 List<String> appointmentSummaries,
                                 List<String> invoiceSummaries) {
        this.patient = Objects.requireNonNull(patient, "Patient must not be null.");
        this.medicalHistorySummaries = medicalHistorySummaries == null
                ? List.of()
                : Collections.unmodifiableList(List.copyOf(medicalHistorySummaries));
        this.appointmentSummaries = appointmentSummaries == null
                ? List.of()
                : Collections.unmodifiableList(List.copyOf(appointmentSummaries));
        this.invoiceSummaries = invoiceSummaries == null
                ? List.of()
                : Collections.unmodifiableList(List.copyOf(invoiceSummaries));
    }

    public Patient getPatient() {
        return patient;
    }

    public List<String> getMedicalHistorySummaries() {
        return medicalHistorySummaries;
    }

    public List<String> getAppointmentSummaries() {
        return appointmentSummaries;
    }

    public List<String> getInvoiceSummaries() {
        return invoiceSummaries;
    }
}
