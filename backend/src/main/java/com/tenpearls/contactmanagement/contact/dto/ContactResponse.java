package com.tenpearls.contactmanagement.contact.dto;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import java.time.Instant;
import java.util.List;

/**
 * A contact as the API returns it. It is built from the entity here, so the entity itself
 * (and the owner's account details) never leaves the server.
 */
public record ContactResponse(
        Long id,
        String firstName,
        String lastName,
        String title,
        List<EmailResponse> emails,
        List<PhoneResponse> phones,
        Instant createdAt) {

    public static ContactResponse from(Contact contact) {
        return new ContactResponse(
                contact.getId(),
                contact.getFirstName(),
                contact.getLastName(),
                contact.getTitle(),
                contact.getEmails().stream()
                        .map(e -> new EmailResponse(e.getId(), e.getAddress(), e.getLabel()))
                        .toList(),
                contact.getPhones().stream()
                        .map(p -> new PhoneResponse(p.getId(), p.getNumber(), p.getLabel()))
                        .toList(),
                contact.getCreatedAt());
    }
}