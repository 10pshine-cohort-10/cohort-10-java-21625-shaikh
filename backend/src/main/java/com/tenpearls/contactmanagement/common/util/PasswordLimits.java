package com.tenpearls.contactmanagement.common.util;

import java.nio.charset.StandardCharsets;

/**
 * Limits that come from BCrypt: it only uses the first 72 BYTES of a password.
 * Letters such as accented ones, or emoji, take more than one byte each.
 */
public final class PasswordLimits {

    public static final int BCRYPT_MAX_BYTES = 72;

    private PasswordLimits() {
    }

    public static boolean exceedsBcryptLimit(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }
}