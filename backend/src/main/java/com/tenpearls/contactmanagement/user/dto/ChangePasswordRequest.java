package com.tenpearls.contactmanagement.user.dto;

import com.tenpearls.contactmanagement.common.util.PasswordLimits;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What the browser sends to change the logged-in user's password.
 * The current password is required, so a stolen login token alone cannot change it.
 */
public record ChangePasswordRequest(

        @NotBlank(message = "current password must not be blank")
        String currentPassword,

        @NotBlank(message = "new password must not be blank")
        @Size(min = 8, max = 72, message = "new password must be 8 to 72 characters")
        String newPassword) {

    /** Validation rule: BCrypt handles at most 72 bytes, and some characters use more than one byte. */
    @AssertTrue(message = "new password must be at most 72 bytes long (some characters count as more than one byte)")
    public boolean isNewPasswordWithinBcryptLimit() {
        return !PasswordLimits.exceedsBcryptLimit(newPassword);
    }

    /** Validation rule: changing to the very same password is pointless, so it is refused. */
    @AssertTrue(message = "new password must be different from the current password")
    public boolean isNewPasswordDifferentFromCurrent() {
        return currentPassword == null || newPassword == null || !currentPassword.equals(newPassword);
    }

    /** Hides both passwords so they can never end up in a log line by accident. */
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=***, newPassword=***]";
    }
}