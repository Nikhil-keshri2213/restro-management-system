package com.restro.billing.exception;

import java.util.UUID;

public class BillNotFoundException extends RuntimeException {

    public BillNotFoundException(UUID billId) {
        super("Bill not found: " + billId);
    }

    public BillNotFoundException(String message) {
        super(message);
    }
}
