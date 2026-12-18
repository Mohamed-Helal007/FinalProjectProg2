package com.hospital.validation;

import com.hospital.scheduling.Doctor;

public class DoctorValidator implements Validator<Doctor> {
    @Override public ValidationResult validate(Doctor d) {
        ValidationResult r = new ValidationResult();
        if (d.getFullName() == null || d.getFullName().isBlank()) r.addError("fullName", "Name is required");
        if (d.getSpecialty() == null || d.getSpecialty().isBlank()) r.addError("specialty", "Specialty is required");
        if (d.getConsultationFee() == null || d.getConsultationFee().signum() < 0) r.addError("consultationFee", "Fee must be 0 or more");
        if (d.getSlotDurationMinutes() <= 0) r.addError("slotDuration", "Slot duration must be positive");
        if (d.getSchedule() == null || d.getSchedule().isEmpty()) r.addError("weeklyHours", "At least one working day is required");
        return r;
    }
}
