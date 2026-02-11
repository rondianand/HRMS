package com.thrikaal.exception;

@SuppressWarnings("serial")
public class DuplicateDocumentException extends RuntimeException {
    public DuplicateDocumentException(String message) {
        super(message);
    }
}