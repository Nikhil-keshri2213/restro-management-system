package com.restro.table.exception;

public class DuplicateTableException extends RuntimeException {

    public DuplicateTableException(String tableNumber) {
        super("Table already exists with number: " + tableNumber);
    }
}