package com.tenpearls.contactmanagement.contact.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tenpearls.contactmanagement.common.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.service.ContactService;
import java.time.Instant;
import java.util.List;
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
class ContactControllerListTest {

    @Mock
    private ContactService contactService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ContactController(contactService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void passesTheCallersIdAndTheQueryParametersToTheServiceAndReturnsThePage() throws Exception {
        ContactResponse ali = new ContactResponse(
                11L, "Ali", "Khan", null, List.of(), List.of(), Instant.parse("2026-12-18T10:00:00Z"));
        when(contactService.list(7L, "ali", 1, 5))
                .thenReturn(new PageResponse<>(List.of(ali), 1, 5, 6, 2));

        mockMvc.perform(get("/api/contacts").principal(loggedInAs("7"))
                        .param("page", "1").param("size", "5").param("search", "ali"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("Ali"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void withoutParametersItAsksForTheFirstPageOfTen() throws Exception {
        when(contactService.list(7L, null, 0, 10))
                .thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/contacts").principal(loggedInAs("7")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void aTokenWhoseSubjectIsNotAUserIdReturns401() throws Exception {
        mockMvc.perform(get("/api/contacts").principal(loggedInAs("abc")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(contactService);
    }

    /** Stands in for what Spring Security provides when a valid token was sent. */
    private static Authentication loggedInAs(String subject) {
        return new UsernamePasswordAuthenticationToken(subject, null);
    }
}