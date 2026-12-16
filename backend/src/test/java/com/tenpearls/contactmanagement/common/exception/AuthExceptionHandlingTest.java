package com.tenpearls.contactmanagement.common.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class AuthExceptionHandlingTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FakeController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void conflictExceptionBecomes409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email already registered"));
    }

    @Test
    void invalidCredentialsBecomes401WithGenericMessage() throws Exception {
        mockMvc.perform(get("/test/login-failure"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid email/phone or password"));
    }

    @Test
    void springSecurityAuthenticationFailureBecomes401WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/unauthenticated"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource"));
    }

    @Test
    void accessDeniedBecomes403WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("You do not have permission to access this resource"));
    }

    /** A tiny controller that exists only to throw the exceptions we want to test. */
    @RestController
    static class FakeController {

        @GetMapping("/test/conflict")
        String conflict() {
            throw new ConflictException("Email already registered");
        }

        @GetMapping("/test/login-failure")
        String loginFailure() {
            throw new InvalidCredentialsException();
        }

        @GetMapping("/test/unauthenticated")
        String unauthenticated() {
            throw new BadCredentialsException("secret internal detail");
        }

        @GetMapping("/test/forbidden")
        String forbidden() {
            throw new AccessDeniedException("secret internal detail");
        }
    }
}

