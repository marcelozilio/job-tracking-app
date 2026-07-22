package com.example.tracking.exception;

public class DatasourceUnavailableException extends RuntimeException {
    public DatasourceUnavailableException(String message) {
        super(message);
    }

    public DatasourceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
