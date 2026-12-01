package com.spendwise.service;

public class EntryValidationException extends RuntimeException {

    private final String field;

    public EntryValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}