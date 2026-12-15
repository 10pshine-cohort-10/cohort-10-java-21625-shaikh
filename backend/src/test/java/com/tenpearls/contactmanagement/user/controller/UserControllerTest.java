package com.tenpearls.contactmanagement.user.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tenpearls.contactmanagement.common.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.user.dto.UserResponse;
import com.tenpearls.contactmanagement.user.service.UserService;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void meReturnsTheCallersProfileWithoutAnyPasswordField() throws Exception {
        when(userService.getProfile(7L))
                .thenReturn(new UserResponse(7L, "ali@example.com", null, Instant.parse("2026-12-15T08:20:00Z")));

        mockMvc.perform(get("/api/users/me").principal(loggedInAs("7")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.email").value("ali@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void meForAUserThatNoLongerExistsReturns404() throws Exception {
        when(userService.getProfile(7L)).thenThrow(new ResourceNotFoundException("User not found"));

        mockMvc.perform(get("/api/users/me").principal(loggedInAs("7")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void aTokenWhoseSubjectIsNotAUserIdReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me").principal(loggedInAs("abc")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    /** Stands in for what Spring Security provides when a valid token was sent. */
    private static Authentication loggedInAs(String subject) {
        return new UsernamePasswordAuthenticationToken(subject, null);
    }
}