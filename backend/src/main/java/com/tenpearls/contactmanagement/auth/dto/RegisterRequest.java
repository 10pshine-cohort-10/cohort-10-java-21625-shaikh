package com.tenpearls.contactmanagement.auth.dto;

import com.tenpearls.contactmanagement.common.util.PasswordLimits;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * What the browser sends to register. A user must give an email, a phone number, or both.
 */
public record RegisterRequest(

        @Email(message = "email must be a valid email address")
        @Size(max = 254, message = "email must be at most 254 characters")
        String email,

        @Pattern(regexp = "^\\+?[0-9]{7,15}$",
                message = "phone must contain 7 to 15 digits, optionally starting with +")
        String phone,

        @NotBlank(message = "password must not be blank")
        @Size(min = 8, max = 72, message = "password must be 8 to 72 characters")
        String password) {

    /** Validation rule: at least one of email or phone must be present. */
    @AssertTrue(message = "either email or phone is required")
    public boolean isEmailOrPhoneProvided() {
        return hasText(email) || hasText(phone);
    }

    /** Validation rule: BCrypt handles at most 72 bytes, and some characters use more than one byte. */
    @AssertTrue(message = "password must be at most 72 bytes long (some characters count as more than one byte)")
    public boolean isPasswordWithinBcryptLimit() {
        return !PasswordLimits.exceedsBcryptLimit(password);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /** Hides the password so it can never end up in a log line by accident. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", phone=" + phone + ", password=***]";
    }
}