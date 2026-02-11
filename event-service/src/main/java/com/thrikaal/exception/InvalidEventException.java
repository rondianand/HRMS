package com.thrikaal.exception;

@SuppressWarnings("serial")
public class InvalidEventException extends RuntimeException {
    public InvalidEventException(String message) {
        super(message);
    }
}
