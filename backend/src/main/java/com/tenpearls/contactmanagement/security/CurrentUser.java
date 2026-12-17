package com.tenpearls.contactmanagement.security;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;

/**
 * Finds out which user is making the request. Our tokens carry the user's id as their
 * subject, and Spring Security exposes it as the authentication's name.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long id(Authentication authentication) {
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException ex) {
            // Cannot happen with a token we issued; treat anything else as not logged in.
            throw new BadCredentialsException("Token subject is not a user id");
        }
    }
}