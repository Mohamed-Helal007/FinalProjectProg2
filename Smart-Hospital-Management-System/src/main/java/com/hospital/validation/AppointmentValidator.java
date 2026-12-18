package com.hospital.validation;

import com.hospital.scheduling.Appointment;
import java.time.*;

public class AppointmentValidator implements Validator<Appointment> {
    private final Clock clock;
    public AppointmentValidator(Clock clock) { this.clock = clock; }

    @Override public ValidationResult validate(Appointment a) {
        ValidationResult r = new ValidationResult();
        if (a.getPatientId() == null || a.getPatientId().isBlank()) r.addError("patientId", "Patient is required");
        if (a.getDateTime() == null || a.getDateTime().isBefore(LocalDateTime.now(clock))) r.addError("dateTime", "Time must be in the future");
        return r;
    }
}
