package com.restro.billing.exception;

public class InvalidBillingOperationException extends RuntimeException {

    public InvalidBillingOperationException(String message) {
        super(message);
    }
}
