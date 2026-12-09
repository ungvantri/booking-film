package com.example.booking_film.customexception;

public class NonRetryableSyncException extends RuntimeException {
    public NonRetryableSyncException(String message) {
        super(message);
    }

    public NonRetryableSyncException(String message, Throwable cause) {
        super(message, cause);
    }
}
