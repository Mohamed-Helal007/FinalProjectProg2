package com.hospital.billing;

import com.hospital.clinical.Consultation;
import com.hospital.scheduling.Doctor;

import java.math.BigDecimal;
import java.util.Objects;

public final class ConsultationChargeAdapter implements BillableItem {
    private final Doctor doctor;
    private final Consultation consultation;

    public ConsultationChargeAdapter(Doctor doctor, Consultation consultation) {
        this.doctor = Objects.requireNonNull(doctor, "doctor");
        this.consultation = Objects.requireNonNull(consultation, "consultation");
    }

    @Override
    public String getItemId() {
        return consultation.getConsultationId();
    }

    @Override
    public String getDescription() {
        return "Consultation - " + doctor.getFullName();
    }

    @Override
    public int getQuantity() {
        return 1;
    }

    @Override
    public BigDecimal getUnitPrice() {
        return doctor.getConsultationFee();
    }

    @Override
    public BigDecimal getLineTotal() {
        return getUnitPrice().multiply(BigDecimal.valueOf(getQuantity()));
    }
}
