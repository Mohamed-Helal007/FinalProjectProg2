package com.hospital.exception;

import com.hospital.validation.ValidationResult;

public class InvalidInputException extends HospitalException {

    private final ValidationResult validationResult;

    public InvalidInputException(ValidationResult validationResult) {
        super("INVALID_INPUT", validationResult == null
                ? "Invalid input provided."
                : validationResult.getSummaryMessage());
        this.validationResult = validationResult;
    }

    public InvalidInputException(String message) {
        super("INVALID_INPUT", message);
        this.validationResult = ValidationResult.ofError(message);
    }

    public ValidationResult getValidationResult() {
        return validationResult;
    }
}
