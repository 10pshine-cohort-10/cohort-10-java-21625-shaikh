package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** One phone number sent by the browser, with its label (WORK, HOME, PERSONAL or OTHER). */
public record PhoneRequest(

        @NotBlank(message = "phone number must not be blank")
        @Pattern(regexp = "^\\+?[0-9]{7,15}$",
                message = "phone number must be 7 to 15 digits, with an optional leading +")
        String number,

        @NotNull(message = "phone label is required (WORK, HOME, PERSONAL or OTHER)")
        PhoneLabel label) {
}
