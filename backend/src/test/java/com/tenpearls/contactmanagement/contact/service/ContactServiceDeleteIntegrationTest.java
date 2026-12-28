package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Deleting with the real service and the in-memory database (rolled back after each test). */
@SpringBootTest
@Transactional
class ContactServiceDeleteIntegrationTest {

    @Autowired
    private ContactService contactService;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User owner;
    private User stranger;
    private Long contactId;

    @BeforeEach
    void seed() {
        owner = userRepository.saveAndFlush(new User("owner@example.com", null, "hash"));
        stranger = userRepository.saveAndFlush(new User("stranger@example.com", null, "hash"));
        Contact contact = new Contact(owner, "Ali", "Khan", null);
        contact.addEmail("ali@work.example.com", EmailLabel.WORK);
        contact.addPhone("+923001234567", PhoneLabel.PERSONAL);
        contactId = contactRepository.saveAndFlush(contact).getId();
        entityManager.clear();
    }

    @Test
    void theOwnerDeletesTheContactAndItsEmailsAndPhonesGoWithIt() {
        contactService.delete(owner.getId(), contactId);
        entityManager.flush();
        entityManager.clear();

        assertThat(contactRepository.findById(contactId)).isEmpty();
        assertThat(entityManager.createQuery("select count(e) from ContactEmail e", Long.class)
                .getSingleResult()).isZero();
        assertThat(entityManager.createQuery("select count(p) from ContactPhone p", Long.class)
                .getSingleResult()).isZero();
    }

    @Test
    void aStrangerCannotDeleteTheContactAndItStaysIntact() {
        assertThatThrownBy(() -> contactService.delete(stranger.getId(), contactId))
                .isInstanceOf(ResourceNotFoundException.class);
        entityManager.flush();
        entityManager.clear();

        Contact stillThere = contactRepository.findById(contactId).orElseThrow();
        assertThat(stillThere.getEmails()).hasSize(1);
        assertThat(stillThere.getPhones()).hasSize(1);
    }
}