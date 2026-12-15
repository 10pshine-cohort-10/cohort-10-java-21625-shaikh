package com.tenpearls.contactmanagement.user.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Real controller, service, database, BCrypt, tokens and security rules working together.
 */
@SpringBootTest
@Transactional
class ChangePasswordIntegrationTest {

    private static final String URL = "/api/users/me/password";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void theNewPasswordReplacesTheOldOneForLogin() throws Exception {
        String token = register("chg@example.com", "old-password-1");

        changePassword(token, "old-password-1", "new-password-2").andExpect(status().isNoContent());

        login("chg@example.com", "old-password-1").andExpect(status().isUnauthorized());
        login("chg@example.com", "new-password-2").andExpect(status().isOk());
    }

    @Test
    void aWrongCurrentPasswordIsRejectedAndNothingChanges() throws Exception {
        String token = register("keep@example.com", "old-password-1");

        changePassword(token, "not-my-password", "new-password-2")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.currentPassword").value("Current password is incorrect"));

        login("keep@example.com", "old-password-1").andExpect(status().isOk());
    }

    @Test
    void changingThePasswordRequiresALogin() throws Exception {
        mockMvc.perform(put(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "old-password-1", "newPassword": "new-password-2"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenOnlyEverChangesItsOwnersPassword() throws Exception {
        String tokenA = register("a.pw@example.com", "password-a-111");
        register("b.pw@example.com", "password-b-222");

        // A's token with B's password is refused, because the account is found from the token, not from the body.
        changePassword(tokenA, "password-b-222", "new-password-9")
                .andExpect(status().isBadRequest());

        changePassword(tokenA, "password-a-111", "new-password-9").andExpect(status().isNoContent());

        login("b.pw@example.com", "password-b-222").andExpect(status().isOk());
        login("a.pw@example.com", "new-password-9").andExpect(status().isOk());
    }

    private ResultActions changePassword(String token, String current, String next) throws Exception {
        return mockMvc.perform(put(URL)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"currentPassword": "%s", "newPassword": "%s"}
                        """.formatted(current, next)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"identifier": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }

    private String register(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}