package com.tenpearls.contactmanagement.contact.repository;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for contacts. Every query is limited to one owner. */
public interface ContactRepository extends JpaRepository<Contact, Long> {

    /**
     * Finds a contact only if it belongs to the given user. Asking for somebody else's contact
     * gives an empty result, exactly like a contact that does not exist, so the service layer
     * can answer both with the same 404 and never reveal that the other contact exists.
     */
    Optional<Contact> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Same owner-only lookup, but the contact row is locked until the transaction ends. A second
     * request for the same contact waits here, so two updates at the same moment cannot mix
     * their emails and phones. Use it only where the contact is about to be changed.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contact c where c.id = :id and c.owner.id = :ownerId")
    Optional<Contact> findByIdAndOwnerIdForUpdate(@Param("id") Long id, @Param("ownerId") Long ownerId);

    /** One page of all contacts of the given user. */
    Page<Contact> findByOwnerId(Long ownerId, Pageable pageable);

    /** How many contacts the given user has. */
    long countByOwnerId(Long ownerId);

    /**
     * One page of the user's contacts whose first name, last name or "first last" full name
     * matches the pattern. The pattern must already be lower case, and its wildcards and
     * escapes are decided by the caller (the backslash is the escape character).
     */
    @Query("""
            select c from Contact c
            where c.owner.id = :ownerId
              and (lower(c.firstName) like :pattern escape '\\'
                or lower(c.lastName) like :pattern escape '\\'
                or lower(concat(c.firstName, ' ', c.lastName)) like :pattern escape '\\')
            """)
    Page<Contact> search(@Param("ownerId") Long ownerId,
                         @Param("pattern") String pattern,
                         Pageable pageable);
}