package com.tenpearls.contactmanagement.common.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class FieldValidationExceptionHandlingTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FakeController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void fieldValidationExceptionBecomes400NamingTheField() throws Exception {
        mockMvc.perform(get("/test/bad-field"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.currentPassword").value("Current password is incorrect"));
    }

    /** A tiny controller that exists only to throw the exception we want to test. */
    @RestController
    static class FakeController {

        @GetMapping("/test/bad-field")
        String badField() {
            throw new FieldValidationException("currentPassword", "Current password is incorrect");
        }
    }
}