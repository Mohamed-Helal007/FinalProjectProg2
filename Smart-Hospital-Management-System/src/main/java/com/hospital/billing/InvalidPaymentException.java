package com.hospital.billing;

import com.hospital.exception.HospitalException;

public class InvalidPaymentException extends HospitalException {
    public InvalidPaymentException(String message) {
        super(message);
    }
}
