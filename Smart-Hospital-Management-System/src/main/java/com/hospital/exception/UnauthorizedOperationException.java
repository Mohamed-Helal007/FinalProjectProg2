package com.hospital.exception;

public class UnauthorizedOperationException extends HospitalException {

    public UnauthorizedOperationException(String message) {
        super("UNAUTHORIZED_OPERATION", message);
    }
}
