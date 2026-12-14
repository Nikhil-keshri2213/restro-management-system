package com.restro.session.exception;

import java.util.UUID;

public class TableNotFoundException extends RuntimeException {

    public TableNotFoundException(UUID tableId) {
        super("Table not found with ID: " + tableId);
    }
}