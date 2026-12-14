package com.tenpearls.contactmanagement.common.exception;

/**
 * Thrown when login fails. The message is deliberately the same whether the account
 * does not exist or the password is wrong, so attackers cannot tell which accounts exist.
 * The global handler turns it into an HTTP 401 response.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email/phone or password");
    }
}