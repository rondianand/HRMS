package com.thrikaal.exception;

@SuppressWarnings("serial")
public class InvalidEventStateException extends RuntimeException {
    public InvalidEventStateException(String message) {
        super(message);
    }
}
