package com.tenpearls.contactmanagement.contact.repository;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for contacts. */
public interface ContactRepository extends JpaRepository<Contact, Long> {

    /**
     * Finds a contact only if it belongs to the given user. Asking for somebody else's contact
     * gives an empty result, exactly like a contact that does not exist, so the service layer
     * can answer both with the same 404 and never reveal that the other contact exists.
     */
    Optional<Contact> findByIdAndOwnerId(Long id, Long ownerId);
}