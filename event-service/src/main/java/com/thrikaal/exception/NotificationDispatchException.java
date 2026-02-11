package com.thrikaal.exception;

public class NotificationDispatchException extends RuntimeException {
    public NotificationDispatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
