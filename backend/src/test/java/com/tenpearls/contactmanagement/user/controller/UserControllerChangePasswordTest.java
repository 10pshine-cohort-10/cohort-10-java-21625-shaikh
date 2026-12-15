package com.tenpearls.contactmanagement.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tenpearls.contactmanagement.common.exception.FieldValidationException;
import com.tenpearls.contactmanagement.common.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.user.dto.ChangePasswordRequest;
import com.tenpearls.contactmanagement.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class UserControllerChangePasswordTest {

    private static final String URL = "/api/users/me/password";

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
    void changePasswordReturns204AndActsOnTheCallersOwnAccount() throws Exception {
        mockMvc.perform(put(URL)
                        .principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "old-password-1", "newPassword": "new-password-2"}
                                """))
                .andExpect(status().isNoContent());

        verify(userService).changePassword(
                eq(7L), eq(new ChangePasswordRequest("old-password-1", "new-password-2")));
    }

    @Test
    void aWrongCurrentPasswordReturns400NamingTheField() throws Exception {
        doThrow(new FieldValidationException("currentPassword", "Current password is incorrect"))
                .when(userService).changePassword(eq(7L), any(ChangePasswordRequest.class));

        mockMvc.perform(put(URL)
                        .principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "wrong-password", "newPassword": "new-password-2"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.currentPassword").value("Current password is incorrect"));
    }

    @Test
    void aNewPasswordEqualToTheCurrentOneReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(put(URL)
                        .principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "same-password-1", "newPassword": "same-password-1"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.newPasswordDifferentFromCurrent").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void aShortNewPasswordReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(put(URL)
                        .principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "old-password-1", "newPassword": "short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.newPassword").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void aMissingBodyReturns400() throws Exception {
        mockMvc.perform(put(URL).principal(loggedInAs("7")))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(userService);
    }

    @Test
    void aTokenWhoseSubjectIsNotAUserIdReturns401() throws Exception {
        mockMvc.perform(put(URL)
                        .principal(loggedInAs("abc"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "old-password-1", "newPassword": "new-password-2"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    /** Stands in for what Spring Security provides when a valid token was sent. */
    private static Authentication loggedInAs(String subject) {
        return new UsernamePasswordAuthenticationToken(subject, null);
    }
}