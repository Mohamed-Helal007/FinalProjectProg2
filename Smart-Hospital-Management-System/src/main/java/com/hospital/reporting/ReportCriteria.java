package com.hospital.reporting;

import java.time.LocalDate;

public final class ReportCriteria {
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String patientId;
    private final String doctorId;
    private final String sortBy;
    private final boolean ascending;

    public ReportCriteria(LocalDate startDate, LocalDate endDate, String patientId, String doctorId, String sortBy, boolean ascending) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.sortBy = sortBy;
        this.ascending = ascending;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getSortBy() {
        return sortBy;
    }

    public boolean isAscending() {
        return ascending;
    }
}
