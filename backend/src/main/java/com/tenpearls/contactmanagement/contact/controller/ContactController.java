package com.tenpearls.contactmanagement.contact.controller;

import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.CreateContactRequest;
import com.tenpearls.contactmanagement.contact.dto.UpdateContactRequest;
import com.tenpearls.contactmanagement.contact.service.ContactService;
import com.tenpearls.contactmanagement.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints for the logged-in user's own contacts. The owner is always taken from the token,
 * never from the URL or the request body.
 */
@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContactResponse create(Authentication authentication,
                                  @Valid @RequestBody CreateContactRequest request) {
        return contactService.create(CurrentUser.id(authentication), request);
    }

    /** One page of my contacts. Pages count from 0; "search" filters by first or last name. */
    @GetMapping
    public PageResponse<ContactResponse> list(Authentication authentication,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size,
                                              @RequestParam(required = false) String search) {
        return contactService.list(CurrentUser.id(authentication), search, page, size);
    }

    /** One of my contacts, with all its emails and phones. 404 if it is not mine or not there. */
    @GetMapping("/{id}")
    public ContactResponse get(Authentication authentication, @PathVariable("id") Long id) {
        return contactService.get(CurrentUser.id(authentication), id);
    }

    /** Replaces one of my contacts. 200 with the new contact; 404 if it is not mine or not there. */
    @PutMapping("/{id}")
    public ContactResponse update(Authentication authentication,
                                  @PathVariable("id") Long id,
                                  @Valid @RequestBody UpdateContactRequest request) {
        return contactService.update(CurrentUser.id(authentication), id, request);
    }

    /** Deletes one of my contacts. 204 on success; 404 if it is not mine or not there. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable("id") Long id) {
        contactService.delete(CurrentUser.id(authentication), id);
    }
}