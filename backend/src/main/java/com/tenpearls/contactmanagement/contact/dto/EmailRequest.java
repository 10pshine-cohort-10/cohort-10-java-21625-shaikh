package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** One email address sent by the browser, with its label (WORK, PERSONAL or OTHER). */
public record EmailRequest(

        @NotBlank(message = "email address must not be blank")
        @Email(message = "email address must be a valid email address")
        @Size(max = 254, message = "email address must be at most 254 characters")
        String address,

        @NotNull(message = "email label is required (WORK, PERSONAL or OTHER)")
        EmailLabel label) {
}
