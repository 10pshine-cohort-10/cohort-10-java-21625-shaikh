package com.tenpearls.contactmanagement.common.exception;

/**
 * Thrown when a request clashes with existing data, for example registering
 * with an email or phone number that already belongs to another user.
 * The global handler turns it into an HTTP 409 response.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}