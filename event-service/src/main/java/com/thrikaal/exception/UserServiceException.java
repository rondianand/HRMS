package com.thrikaal.exception;

@SuppressWarnings("serial")
public class UserServiceException extends RuntimeException {
    public UserServiceException(String message) {
        super(message);
    }
}
