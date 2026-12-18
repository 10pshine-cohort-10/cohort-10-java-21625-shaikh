package com.tenpearls.contactmanagement.contact.service;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.CreateContactRequest;
import com.tenpearls.contactmanagement.contact.dto.EmailRequest;
import com.tenpearls.contactmanagement.contact.dto.PhoneRequest;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The business rules for contacts. Every method takes the id of the logged-in user. */
@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    public ContactService(ContactRepository contactRepository, UserRepository userRepository) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
    }

    /** Creates a contact owned by the given user, together with its emails and phones. */
    @Transactional
    public ContactResponse create(Long userId, CreateContactRequest request) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Contact contact = new Contact(
                owner,
                request.firstName().trim(),
                request.lastName().trim(),
                cleanTitle(request.title()));
        for (EmailRequest email : orEmpty(request.emails())) {
            contact.addEmail(email.address(), email.label());
        }
        for (PhoneRequest phone : orEmpty(request.phones())) {
            contact.addPhone(phone.number(), phone.label());
        }

        Contact saved = contactRepository.save(contact);
        // Only ids are logged: names, emails and phones are personal data.
        log.info("Contact created: contactId={} userId={}", saved.getId(), userId);
        return ContactResponse.from(saved);
    }

    /** A title that is missing or only spaces is stored as "no title". */
    private static String cleanTitle(String title) {
        if (title == null || title.isBlank()) {
            return null;
        }
        return title.trim();
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
