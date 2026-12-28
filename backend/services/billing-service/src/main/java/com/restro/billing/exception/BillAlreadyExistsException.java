package com.restro.billing.exception;

import java.util.UUID;

public class BillAlreadyExistsException extends RuntimeException {

    public BillAlreadyExistsException(UUID sessionId) {
        super("A bill already exists for session: " + sessionId);
    }
}
