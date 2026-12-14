package com.restro.session.exception;

import java.util.UUID;

public class SessionNotFoundException extends RuntimeException {

    public SessionNotFoundException(UUID sessionId) {
        super("Dining session not found with ID: " + sessionId);
    }
}