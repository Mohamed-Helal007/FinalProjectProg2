package com.hospital.validation;

import com.hospital.security.User;

public class UserValidator implements Validator<User> {

    @Override
    public ValidationResult validate(User user) {
        ValidationResult result = new ValidationResult();
        if (user == null) {
            result.addError("user", "User account must not be null.");
            return result;
        }
        if (!ValidationUtils.isValidUsername(user.getUsername())) {
            result.addError("username", "Username must be 3-30 characters (letters, digits, ., _, -).");
        }
        if (ValidationUtils.isBlank(user.getPasswordHash())) {
            result.addError("passwordHash", "Password hash must not be empty.");
        }
        if (user.getRole() == null) {
            result.addError("role", "User role is required.");
        }
        return result;
    }
}
