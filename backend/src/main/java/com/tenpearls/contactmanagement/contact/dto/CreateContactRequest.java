package com.tenpearls.contactmanagement.contact.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * What the browser sends to create a contact. There is no owner field: the owner is always
 * the logged-in user, taken from the token. The emails and phones lists may be left out.
 */
public record CreateContactRequest(

        @NotBlank(message = "first name must not be blank")
        @Size(max = 100, message = "first name must be at most 100 characters")
        String firstName,

        @NotBlank(message = "last name must not be blank")
        @Size(max = 100, message = "last name must be at most 100 characters")
        String lastName,

        @Size(max = 100, message = "title must be at most 100 characters")
        String title,

        @Size(max = 10, message = "a contact can have at most 10 emails")
        List<@NotNull(message = "email entries must not be null") @Valid EmailRequest> emails,

        @Size(max = 10, message = "a contact can have at most 10 phones")
        List<@NotNull(message = "phone entries must not be null") @Valid PhoneRequest> phones) {
}
