package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;

/** One phone number as the API returns it. */
public record PhoneResponse(Long id, String number, PhoneLabel label) {
}
