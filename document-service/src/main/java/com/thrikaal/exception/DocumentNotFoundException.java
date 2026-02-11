package com.thrikaal.exception;

@SuppressWarnings("serial")
public class DocumentNotFoundException extends RuntimeException {
    public DocumentNotFoundException(String message) {
        super(message);
    }
}
