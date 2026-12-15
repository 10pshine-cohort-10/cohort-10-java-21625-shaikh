package com.tenpearls.contactmanagement.common.exception;

/**
 * Thrown when one specific input field is wrong in a way only the business logic can tell,
 * for example a wrong current password. The global handler turns it into an HTTP 400 that
 * names the field, so the screen can show the message under that field.
 */
public class FieldValidationException extends RuntimeException {

    private final String field;

    public FieldValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}