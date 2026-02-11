package com.thrikaal.exception;

@SuppressWarnings("serial")
public class NotificationDispatchException extends RuntimeException {
    public NotificationDispatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
