package com.tenpearls.contactmanagement.contact.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tenpearls.contactmanagement.common.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.EmailResponse;
import com.tenpearls.contactmanagement.contact.dto.UpdateContactRequest;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.service.ContactService;
import java.time.Instant;
import java.util.List;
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
class ContactControllerUpdateTest {

    private static final String VALID_BODY = """
            {"firstName":"Ali","lastName":"Khan","title":"Manager",
             "emails":[{"address":"ali@work.example.com","label":"WORK"}],
             "phones":[]}
            """;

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
    void validRequestReturns200AndTheUpdatedContact() throws Exception {
        when(contactService.update(eq(7L), eq(11L), any(UpdateContactRequest.class)))
                .thenReturn(new ContactResponse(
                        11L, "Ali", "Khan", "Manager",
                        List.of(new EmailResponse(5L, "ali@work.example.com", EmailLabel.WORK)),
                        List.of(), Instant.parse("2026-12-18T10:00:00Z")));

        mockMvc.perform(put("/api/contacts/11").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.title").value("Manager"))
                .andExpect(jsonPath("$.emails[0].id").value(5))
                .andExpect(jsonPath("$.emails[0].address").value("ali@work.example.com"));
    }

    @Test
    void aBlankFirstNameReturns400AndNothingIsChanged() throws Exception {
        mockMvc.perform(put("/api/contacts/11").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"  \",\"lastName\":\"Khan\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.firstName").exists());

        verifyNoInteractions(contactService);
    }

    @Test
    void anInvalidEmailAddressReturns400() throws Exception {
        mockMvc.perform(put("/api/contacts/11").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ali","lastName":"Khan",
                                 "emails":[{"address":"not-an-email","label":"WORK"}]}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void aContactThatIsNotFoundReturns404() throws Exception {
        when(contactService.update(eq(7L), eq(99L), any(UpdateContactRequest.class)))
                .thenThrow(new ResourceNotFoundException("Contact not found"));

        mockMvc.perform(put("/api/contacts/99").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Contact not found"));
    }

    @Test
    void anIdThatIsNotANumberReturns400() throws Exception {
        mockMvc.perform(put("/api/contacts/abc").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.id").value("has an invalid value"));

        verifyNoInteractions(contactService);
    }

    @Test
    void aTokenWhoseSubjectIsNotAUserIdReturns401() throws Exception {
        mockMvc.perform(put("/api/contacts/11").principal(loggedInAs("abc"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(contactService);
    }

    /** Stands in for what Spring Security provides when a valid token was sent. */
    private static Authentication loggedInAs(String subject) {
        return new UsernamePasswordAuthenticationToken(subject, null);
    }
}