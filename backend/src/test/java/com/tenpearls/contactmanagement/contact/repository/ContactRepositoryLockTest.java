package com.tenpearls.contactmanagement.contact.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * The locking lookup must behave exactly like the normal owner-only lookup (and run on the
 * database). That two requests really queue up on a lock is checked on SQL Server by hand.
 */
@SpringBootTest
@Transactional
class ContactRepositoryLockTest {

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void theLockingLookupReturnsTheContactToItsOwnerAndHidesItFromEveryoneElse() {
        User owner = userRepository.saveAndFlush(new User("owner@example.com", null, "hash"));
        User stranger = userRepository.saveAndFlush(new User("stranger@example.com", null, "hash"));
        Long id = contactRepository.saveAndFlush(new Contact(owner, "Ali", "Khan", null)).getId();
        entityManager.clear();

        assertThat(contactRepository.findByIdAndOwnerIdForUpdate(id, owner.getId())).isPresent();
        assertThat(contactRepository.findByIdAndOwnerIdForUpdate(id, stranger.getId())).isEmpty();
    }

    @Test
    void aMissingContactGivesAnEmptyResult() {
        User owner = userRepository.saveAndFlush(new User("owner@example.com", null, "hash"));

        assertThat(contactRepository.findByIdAndOwnerIdForUpdate(99999L, owner.getId())).isEmpty();
    }
}