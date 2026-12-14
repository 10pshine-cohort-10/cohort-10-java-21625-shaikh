package com.tenpearls.contactmanagement.common.exception;

/**
 * Thrown when something the client asked for does not exist,
 * for example a contact with an unknown id. The global handler turns it into HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}