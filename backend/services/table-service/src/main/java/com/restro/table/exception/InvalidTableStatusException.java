package com.restro.table.exception;

public class InvalidTableStatusException extends RuntimeException {

    public InvalidTableStatusException(String message) {
        super(message);
    }
}