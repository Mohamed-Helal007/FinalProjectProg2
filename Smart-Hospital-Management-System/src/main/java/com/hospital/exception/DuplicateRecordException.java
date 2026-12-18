package com.hospital.exception;

public class DuplicateRecordException extends HospitalException {

    public DuplicateRecordException(String message) {
        super("DUPLICATE_RECORD", message);
    }
}
