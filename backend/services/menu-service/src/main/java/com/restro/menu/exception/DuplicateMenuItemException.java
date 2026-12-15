package com.restro.menu.exception;

public class DuplicateMenuItemException extends RuntimeException {

    public DuplicateMenuItemException(String message) {
        super(message);
    }
}