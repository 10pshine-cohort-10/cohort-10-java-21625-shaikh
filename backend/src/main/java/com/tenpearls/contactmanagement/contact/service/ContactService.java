package com.tenpearls.contactmanagement.contact.service;

import com.tenpearls.contactmanagement.common.exception.ConflictException;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.CreateContactRequest;
import com.tenpearls.contactmanagement.contact.dto.EmailRequest;
import com.tenpearls.contactmanagement.contact.dto.PhoneRequest;
import com.tenpearls.contactmanagement.contact.dto.UpdateContactRequest;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The business rules for contacts. Every method takes the id of the logged-in user. */
@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    /** The most contacts one page may hold, so nobody can ask for the whole table at once. */
    static final int MAX_PAGE_SIZE = 50;

    /**
     * The most contacts one user may have, so a single account cannot fill the database.
     * This is a soft limit: two requests arriving at the very same moment could both pass the
     * check and overshoot by a few contacts, which is fine for protecting storage.
     */
    static final int MAX_CONTACTS_PER_USER = 1000;

    /**
     * The longest search text that can match anything: a 100-character first name, a space and
     * a 100-character last name. A longer search can never match, so it is answered with an
     * empty page instead of being cut short (cutting it would change what it finds).
     */
    static final int MAX_SEARCH_LENGTH = 201;

    /** Contacts are listed by last name, then first name; the id keeps the order stable. */
    private static final Sort SORT = Sort.by("lastName", "firstName", "id");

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

        if (contactRepository.countByOwnerId(userId) >= MAX_CONTACTS_PER_USER) {
            log.warn("Contact limit reached: userId={}", userId);
            throw new ConflictException(
                    "Contact limit reached: you can have at most " + MAX_CONTACTS_PER_USER + " contacts");
        }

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

    /**
     * Replaces one contact of the given user: new names and title, and emails and phones that
     * become exactly the lists in the request. Somebody else's contact is answered exactly like
     * a missing one (404). The owner of a contact can never change. The contact row is locked
     * while it is changed, so two updates at the same moment run one after the other and cannot
     * mix their lists.
     */
    @Transactional
    public ContactResponse update(Long userId, Long contactId, UpdateContactRequest request) {
        Contact contact = contactRepository.findByIdAndOwnerIdForUpdate(contactId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));

        contact.changeDetails(
                request.firstName().trim(),
                request.lastName().trim(),
                cleanTitle(request.title()));
        contact.clearEmails();
        contact.clearPhones();
        for (EmailRequest email : orEmpty(request.emails())) {
            contact.addEmail(email.address(), email.label());
        }
        for (PhoneRequest phone : orEmpty(request.phones())) {
            contact.addPhone(phone.number(), phone.label());
        }

        // saveAndFlush writes the changes now, so the new emails and phones already have their
        // database ids when the response is built.
        Contact saved = contactRepository.saveAndFlush(contact);
        log.info("Contact updated: contactId={} userId={}", contactId, userId);
        return ContactResponse.from(saved);
    }

    /**
     * Lists one page of the given user's own contacts. A missing or blank search lists them
     * all. Pages count from 0; a negative page becomes 0 and the size is kept between 1 and 50.
     */
    @Transactional(readOnly = true)
    public PageResponse<ContactResponse> list(Long userId, String search, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                SORT);

        String term = search == null ? "" : search.trim();
        if (term.length() > MAX_SEARCH_LENGTH) {
            // No name can be this long, so nothing can match: skip the database entirely.
            return PageResponse.from(Page.<ContactResponse>empty(pageable));
        }

        Page<Contact> result = term.isEmpty()
                ? contactRepository.findByOwnerId(userId, pageable)
                : contactRepository.search(userId, toContainsPattern(term), pageable);

        // The search text is not logged: a name is personal data.
        log.debug("Contacts listed: userId={} page={} size={} found={}",
                userId, pageable.getPageNumber(), pageable.getPageSize(), result.getTotalElements());
        return PageResponse.from(result.map(ContactResponse::from));
    }

    /**
     * Returns one contact of the given user. A contact that belongs to somebody else looks
     * exactly like a contact that does not exist (404), so nobody can discover which ids are used.
     */
    @Transactional(readOnly = true)
    public ContactResponse get(Long userId, Long contactId) {
        Contact contact = contactRepository.findByIdAndOwnerId(contactId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
        return ContactResponse.from(contact);
    }

    /**
     * Deletes one contact of the given user, together with its emails and phones. As in
     * {@link #get}, somebody else's contact is answered exactly like a missing one (404). The
     * contact row is locked first, so a delete and an update at the same moment run one after
     * the other: a delete never works with emails and phones that an update just replaced.
     */
    @Transactional
    public void delete(Long userId, Long contactId) {
        Contact contact = contactRepository.findByIdAndOwnerIdForUpdate(contactId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
        contactRepository.delete(contact);
        log.info("Contact deleted: contactId={} userId={}", contactId, userId);
    }

    /**
     * Turns what the user typed into a "contains" pattern: lower case, with the characters that
     * mean something to LIKE escaped so they match literally. The backslash is the escape
     * character and must be handled first. The characters are % and _ (all databases) and [
     * (SQL Server treats [ab] as "one character that is a or b").
     */
    private static String toContainsPattern(String term) {
        String escaped = term.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
                .replace("[", "\\[");
        return "%" + escaped + "%";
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