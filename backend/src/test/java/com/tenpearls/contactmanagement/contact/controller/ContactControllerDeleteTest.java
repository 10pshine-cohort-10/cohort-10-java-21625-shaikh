package com.tenpearls.contactmanagement.contact.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tenpearls.contactmanagement.common.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.service.ContactService;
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
class ContactControllerDeleteTest {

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
    void deletingMyContactReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete("/api/contacts/11").principal(loggedInAs("7")))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(contactService).delete(7L, 11L);
    }

    @Test
    void aContactThatIsNotFoundReturns404() throws Exception {
        doThrow(new ResourceNotFoundException("Contact not found")).when(contactService).delete(7L, 99L);

        mockMvc.perform(delete("/api/contacts/99").principal(loggedInAs("7")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Contact not found"));
    }

    @Test
    void anIdThatIsNotANumberReturns400() throws Exception {
        mockMvc.perform(delete("/api/contacts/abc").principal(loggedInAs("7")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.id").value("has an invalid value"));

        verifyNoInteractions(contactService);
    }

    @Test
    void aTokenWhoseSubjectIsNotAUserIdReturns401() throws Exception {
        mockMvc.perform(delete("/api/contacts/11").principal(loggedInAs("abc")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(contactService);
    }

    /** Stands in for what Spring Security provides when a valid token was sent. */
    private static Authentication loggedInAs(String subject) {
        return new UsernamePasswordAuthenticationToken(subject, null);
    }
}