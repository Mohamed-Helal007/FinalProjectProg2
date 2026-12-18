package com.hospital.validation;

public interface Validator<T> {

    ValidationResult validate(T target);
}
