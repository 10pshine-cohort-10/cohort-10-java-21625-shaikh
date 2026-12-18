package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.EmailLabel;

/** One email address as the API returns it. */
public record EmailResponse(Long id, String address, EmailLabel label) {
}
