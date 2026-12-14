package com.restro.session.exception;

public class InvalidSessionStatusException extends RuntimeException {

    public InvalidSessionStatusException(String message) {
        super(message);
    }
}