package com.restro.table.exception;

import java.util.UUID;

public class TableNotFoundException extends RuntimeException {

    public TableNotFoundException(UUID tableId) {
        super("Restaurant table not found with ID: " + tableId);
    }
}