package com.tenpearls.contactmanagement.auth.dto;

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

class RegisterRequestValidationTest {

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

    private Set<String> invalidFields(RegisterRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void emailOnlyIsValid() {
        assertThat(invalidFields(new RegisterRequest("ali@example.com", null, "password123"))).isEmpty();
    }

    @Test
    void phoneOnlyIsValid() {
        assertThat(invalidFields(new RegisterRequest(null, "+923001234567", "password123"))).isEmpty();
    }

    @Test
    void missingEmailAndPhoneIsRejected() {
        assertThat(invalidFields(new RegisterRequest(null, null, "password123")))
                .containsExactly("emailOrPhoneProvided");
    }

    @Test
    void badEmailIsRejected() {
        assertThat(invalidFields(new RegisterRequest("not-an-email", null, "password123")))
                .containsExactly("email");
    }

    @Test
    void badPhoneIsRejected() {
        assertThat(invalidFields(new RegisterRequest(null, "12ab", "password123")))
                .contains("phone");
    }

    @Test
    void shortPasswordIsRejected() {
        assertThat(invalidFields(new RegisterRequest("ali@example.com", null, "short")))
                .containsExactly("password");
    }

    @Test
    void toStringNeverShowsThePassword() {
        RegisterRequest register = new RegisterRequest("ali@example.com", null, "secret-pass-123");
        LoginRequest login = new LoginRequest("ali@example.com", "secret-pass-123");

        assertThat(register.toString()).doesNotContain("secret-pass-123");
        assertThat(login.toString()).doesNotContain("secret-pass-123");
    }
}