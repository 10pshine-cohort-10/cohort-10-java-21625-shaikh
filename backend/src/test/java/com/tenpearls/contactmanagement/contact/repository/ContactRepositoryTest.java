package com.tenpearls.contactmanagement.contact.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.ContactEmail;
import com.tenpearls.contactmanagement.contact.entity.ContactPhone;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data-access layer tests for contacts, run against the in-memory H2 database.
 * Every test is rolled back afterwards, so tests never affect each other.
 */
@SpringBootTest
@Transactional
class ContactRepositoryTest {

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User newUser(String email) {
        return userRepository.saveAndFlush(new User(email, null, "hash"));
    }

    @Test
    void savesAContactWithItsEmailsAndPhonesAndReadsThemBack() {
        User owner = newUser("owner@example.com");
        Contact contact = new Contact(owner, "Ali", "Khan", "Engineer");
        contact.addEmail("ali@work.example.com", EmailLabel.WORK);
        contact.addEmail("ali@home.example.com", EmailLabel.PERSONAL);
        contact.addPhone("+923001234567", PhoneLabel.PERSONAL);
        contact.addPhone("+922112345678", PhoneLabel.WORK);
        Long id = contactRepository.saveAndFlush(contact).getId();
        // Forget what is held in memory, so the next read really comes from the database.
        entityManager.clear();

        Contact found = contactRepository.findById(id).orElseThrow();

        assertThat(found.getFirstName()).isEqualTo("Ali");
        assertThat(found.getLastName()).isEqualTo("Khan");
        assertThat(found.getTitle()).isEqualTo("Engineer");
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getOwner().getId()).isEqualTo(owner.getId());
        assertThat(found.getEmails())
                .extracting(ContactEmail::getAddress, ContactEmail::getLabel)
                .containsExactly(
                        tuple("ali@work.example.com", EmailLabel.WORK),
                        tuple("ali@home.example.com", EmailLabel.PERSONAL));
        assertThat(found.getPhones())
                .extracting(ContactPhone::getNumber, ContactPhone::getLabel)
                .containsExactly(
                        tuple("+923001234567", PhoneLabel.PERSONAL),
                        tuple("+922112345678", PhoneLabel.WORK));
    }

    @Test
    void aContactMayHaveNoTitleNoEmailsAndNoPhones() {
        User owner = newUser("owner@example.com");
        Long id = contactRepository.saveAndFlush(new Contact(owner, "Sara", "Ahmed", null)).getId();
        entityManager.clear();

        Contact found = contactRepository.findById(id).orElseThrow();

        assertThat(found.getTitle()).isNull();
        assertThat(found.getEmails()).isEmpty();
        assertThat(found.getPhones()).isEmpty();
    }

    @Test
    void findByIdAndOwnerIdReturnsTheContactToItsOwner() {
        User owner = newUser("owner@example.com");
        Long id = contactRepository.saveAndFlush(new Contact(owner, "Ali", "Khan", null)).getId();
        entityManager.clear();

        assertThat(contactRepository.findByIdAndOwnerId(id, owner.getId())).isPresent();
    }

    @Test
    void findByIdAndOwnerIdHidesTheContactFromEveryoneElse() {
        User owner = newUser("owner@example.com");
        User stranger = newUser("stranger@example.com");
        Long id = contactRepository.saveAndFlush(new Contact(owner, "Ali", "Khan", null)).getId();
        entityManager.clear();

        assertThat(contactRepository.findByIdAndOwnerId(id, stranger.getId())).isEmpty();
    }

    @Test
    void deletingAContactAlsoDeletesItsEmailsAndPhones() {
        User owner = newUser("owner@example.com");
        Contact contact = new Contact(owner, "Ali", "Khan", null);
        contact.addEmail("ali@work.example.com", EmailLabel.WORK);
        contact.addPhone("+923001234567", PhoneLabel.PERSONAL);
        Long id = contactRepository.saveAndFlush(contact).getId();

        contactRepository.deleteById(id);
        contactRepository.flush();
        entityManager.clear();

        assertThat(contactRepository.findById(id)).isEmpty();
        assertThat(entityManager.createQuery("select count(e) from ContactEmail e", Long.class)
                .getSingleResult()).isZero();
        assertThat(entityManager.createQuery("select count(p) from ContactPhone p", Long.class)
                .getSingleResult()).isZero();
    }
}