package com.hospital.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ValidationResult {

    private final List<String> errors = new ArrayList<>();

    public static ValidationResult ok() {
        return new ValidationResult();
    }

    public static ValidationResult ofError(String message) {
        ValidationResult result = new ValidationResult();
        result.addError(message);
        return result;
    }

    public void addError(String field, String message) {
        if (field == null || field.isBlank()) {
            addError(message);
        } else {
            errors.add(field.trim() + ": " + message);
        }
    }

    public void addError(String message) {
        if (message != null && !message.isBlank()) {
            errors.add(message.trim());
        }
    }

    public void merge(ValidationResult other) {
        if (other != null) {
            this.errors.addAll(other.errors);
        }
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public String getSummaryMessage() {
        if (errors.isEmpty()) {
            return "Valid";
        }
        return String.join("; ", errors);
    }
}
