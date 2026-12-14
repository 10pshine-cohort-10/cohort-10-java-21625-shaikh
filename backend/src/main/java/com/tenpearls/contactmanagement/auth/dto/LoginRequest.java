package com.tenpearls.contactmanagement.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * What the browser sends to log in. The identifier is either the email or the phone number.
 */
public record LoginRequest(

        @NotBlank(message = "email or phone must not be blank")
        String identifier,

        @NotBlank(message = "password must not be blank")
        String password) {

    /** Hides the password so it can never end up in a log line by accident. */
    @Override
    public String toString() {
        return "LoginRequest[identifier=" + identifier + ", password=***]";
    }
}