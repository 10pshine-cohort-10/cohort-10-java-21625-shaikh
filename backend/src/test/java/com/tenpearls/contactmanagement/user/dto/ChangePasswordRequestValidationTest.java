package com.tenpearls.contactmanagement.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ChangePasswordRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private Set<String> invalidFields(ChangePasswordRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void aProperRequestIsValid() {
        assertThat(invalidFields(new ChangePasswordRequest("old-password-1", "new-password-2"))).isEmpty();
    }

    @Test
    void aBlankCurrentPasswordIsRejected() {
        assertThat(invalidFields(new ChangePasswordRequest("", "new-password-2")))
                .containsExactly("currentPassword");
    }

    @Test
    void aShortNewPasswordIsRejected() {
        assertThat(invalidFields(new ChangePasswordRequest("old-password-1", "short")))
                .containsExactly("newPassword");
    }

    @Test
    void aNewPasswordOver72BytesIsRejectedEvenWithFewCharacters() {
        // 40 characters, but 80 bytes in UTF-8.
        String tooLong = "\u00e9".repeat(40);

        assertThat(invalidFields(new ChangePasswordRequest("old-password-1", tooLong)))
                .containsExactly("newPasswordWithinBcryptLimit");
    }

    @Test
    void aNewPasswordEqualToTheCurrentOneIsRejected() {
        assertThat(invalidFields(new ChangePasswordRequest("same-password-1", "same-password-1")))
                .containsExactly("newPasswordDifferentFromCurrent");
    }

    @Test
    void toStringNeverShowsEitherPassword() {
        String text = new ChangePasswordRequest("old-secret-111", "new-secret-222").toString();

        assertThat(text).doesNotContain("old-secret-111").doesNotContain("new-secret-222");
    }
}