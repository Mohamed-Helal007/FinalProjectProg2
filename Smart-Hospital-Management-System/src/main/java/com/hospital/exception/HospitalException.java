package com.hospital.exception;

import java.time.LocalDateTime;

public class HospitalException extends RuntimeException {

    private final String errorCode;
    private final LocalDateTime timestamp;

    public HospitalException(String message) {
        this("HOSP_ERROR", message, null);
    }

    public HospitalException(String errorCode, String message) {
        this(errorCode, message, null);
    }

    public HospitalException(String message, Throwable cause) {
        this("HOSP_ERROR", message, cause);
    }

    public HospitalException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode == null || errorCode.isBlank() ? "HOSP_ERROR" : errorCode;
        this.timestamp = LocalDateTime.now();
    }

    public String getErrorCode() {
        return errorCode;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
