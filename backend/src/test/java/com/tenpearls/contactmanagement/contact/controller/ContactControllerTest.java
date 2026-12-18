package com.tenpearls.contactmanagement.contact.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tenpearls.contactmanagement.common.exception.GlobalExceptionHandler;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.CreateContactRequest;
import com.tenpearls.contactmanagement.contact.dto.EmailResponse;
import com.tenpearls.contactmanagement.contact.dto.PhoneResponse;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;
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
class ContactControllerTest {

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
    void validRequestReturns201AndTheSavedContact() throws Exception {
        when(contactService.create(eq(7L), any(CreateContactRequest.class)))
                .thenReturn(new ContactResponse(
                        11L, "Ali", "Khan", "Engineer",
                        List.of(new EmailResponse(1L, "ali@work.example.com", EmailLabel.WORK)),
                        List.of(new PhoneResponse(2L, "+923001234567", PhoneLabel.PERSONAL)),
                        Instant.parse("2026-12-18T10:00:00Z")));

        mockMvc.perform(post("/api/contacts").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ali","lastName":"Khan","title":"Engineer",
                                 "emails":[{"address":"ali@work.example.com","label":"WORK"}],
                                 "phones":[{"number":"+923001234567","label":"PERSONAL"}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.firstName").value("Ali"))
                .andExpect(jsonPath("$.emails[0].address").value("ali@work.example.com"))
                .andExpect(jsonPath("$.emails[0].label").value("WORK"))
                .andExpect(jsonPath("$.phones[0].number").value("+923001234567"))
                .andExpect(jsonPath("$.owner").doesNotExist())
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void aBlankFirstNameReturns400AndNothingIsCreated() throws Exception {
        mockMvc.perform(post("/api/contacts").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"  \",\"lastName\":\"Khan\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void anInvalidEmailAddressReturns400() throws Exception {
        mockMvc.perform(post("/api/contacts").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ali","lastName":"Khan",
                                 "emails":[{"address":"not-an-email","label":"WORK"}]}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void anInvalidPhoneNumberReturns400() throws Exception {
        mockMvc.perform(post("/api/contacts").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ali","lastName":"Khan",
                                 "phones":[{"number":"abc","label":"HOME"}]}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void aMissingLabelReturns400() throws Exception {
        mockMvc.perform(post("/api/contacts").principal(loggedInAs("7"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ali","lastName":"Khan",
                                 "emails":[{"address":"ali@work.example.com"}]}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactService);
    }

    @Test
    void aTokenWhoseSubjectIsNotAUserIdReturns401() throws Exception {
        mockMvc.perform(post("/api/contacts").principal(loggedInAs("abc"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ali\",\"lastName\":\"Khan\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(contactService);
    }

    /** Stands in for what Spring Security provides when a valid token was sent. */
    private static Authentication loggedInAs(String subject) {
        return new UsernamePasswordAuthenticationToken(subject, null);
    }
}
