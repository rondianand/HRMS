package com.thrikaal.exception;

@SuppressWarnings("serial")
public class FileStorageException extends RuntimeException {
    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
