package com.tenpearls.contactmanagement.contact.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * What the browser sends to change a contact. It replaces the whole contact: the names and title
 * are overwritten, and the emails and phones become exactly the lists sent here (a list that is
 * left out means "none"). There is no owner field: the owner never changes.
 */
public record UpdateContactRequest(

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
