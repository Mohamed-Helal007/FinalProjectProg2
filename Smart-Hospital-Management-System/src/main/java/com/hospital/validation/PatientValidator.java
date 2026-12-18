package com.hospital.validation;

import com.hospital.patient.Patient;

import java.time.LocalDate;

public class PatientValidator implements Validator<Patient> {

    @Override
    public ValidationResult validate(Patient patient) {
        ValidationResult result = new ValidationResult();
        if (patient == null) {
            result.addError("patient", "Patient record must not be null.");
            return result;
        }
        if (ValidationUtils.isBlank(patient.getFullName()) || patient.getFullName().trim().length() < 2) {
            result.addError("fullName", "Patient full name must contain at least 2 characters.");
        }
        if (!ValidationUtils.isValidPhone(patient.getPhone())) {
            result.addError("phone", "Phone number must contain 7 to 15 digits (optional +, spaces, or dashes).");
        }
        if (ValidationUtils.isBlank(patient.getAddress())) {
            result.addError("address", "Patient address is required.");
        }
        LocalDate dob = patient.getDateOfBirth();
        if (dob == null) {
            result.addError("dateOfBirth", "Date of birth is required.");
        } else if (!ValidationUtils.isNotFutureDate(dob)) {
            result.addError("dateOfBirth", "Date of birth cannot be in the future.");
        } else if (dob.isBefore(LocalDate.now().minusYears(130))) {
            result.addError("dateOfBirth", "Date of birth is out of realistic range.");
        }
        if (ValidationUtils.isBlank(patient.getEmergencyContact())) {
            result.addError("emergencyContact", "Emergency contact information is required.");
        }
        if (patient.getStatus() == null) {
            result.addError("status", "Patient status is required.");
        }
        return result;
    }
}
