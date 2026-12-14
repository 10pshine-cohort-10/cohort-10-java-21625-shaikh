package com.tenpearls.contactmanagement.auth.dto;

/**
 * What the API returns after a successful register or login.
 * The browser sends the token back on every later request.
 */
public record AuthResponse(String token, String tokenType, long expiresInSeconds) {

    public static AuthResponse bearer(String token, long expiresInSeconds) {
        return new AuthResponse(token, "Bearer", expiresInSeconds);
    }
}