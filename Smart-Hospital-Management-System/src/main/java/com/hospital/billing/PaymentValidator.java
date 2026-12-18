package com.hospital.billing;

import com.hospital.validation.ValidationResult;
import com.hospital.validation.Validator;

import java.math.BigDecimal;

public final class PaymentValidator implements Validator<Payment> {
    @Override
    public ValidationResult validate(Payment payment) {
        return validate(payment, null);
    }

    public ValidationResult validate(Payment payment, BigDecimal remainingBalance) {
        ValidationResult result = new ValidationResult();
        if (payment == null) {
            result.addError("payment", "Payment is required");
            return result;
        }
        if (payment.getAmount() == null || payment.getAmount().signum() <= 0) {
            result.addError("amount", "Amount must be greater than zero");
        }
        if (payment.getMethod() == null) {
            result.addError("method", "Payment method is required");
        }
        if (payment.getInvoiceId() == null || payment.getInvoiceId().isBlank()) {
            result.addError("invoiceId", "Invoice id is required");
        }
        if (remainingBalance != null && payment.getAmount() != null && payment.getAmount().compareTo(remainingBalance) > 0) {
            result.addError("amount", "Amount exceeds the remaining balance");
        }
        return result;
    }
}
