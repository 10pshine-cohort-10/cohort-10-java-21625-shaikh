package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.EmailRequest;
import com.tenpearls.contactmanagement.contact.dto.UpdateContactRequest;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Updating with the real service and the in-memory database (rolled back after each test). */
@SpringBootTest
@Transactional
class ContactServiceUpdateIntegrationTest {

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
        Contact contact = new Contact(owner, "Old", "Name", null);
        contact.addEmail("old@example.com", EmailLabel.WORK);
        contact.addPhone("+923001111111", PhoneLabel.HOME);
        contactId = contactRepository.saveAndFlush(contact).getId();
        entityManager.clear();
    }

    @Test
    void theOwnerUpdatesTheContactAndTheOldEmailsAndPhonesAreReplacedInTheDatabase() {
        UpdateContactRequest request = new UpdateContactRequest(
                "Ali", "Khan", "Manager",
                List.of(new EmailRequest("new@example.com", EmailLabel.PERSONAL)),
                null);

        ContactResponse response = contactService.update(owner.getId(), contactId, request);
        entityManager.flush();
        entityManager.clear();

        assertThat(response.emails()).hasSize(1);
        assertThat(response.emails().get(0).id()).isNotNull();
        Contact stored = contactRepository.findById(contactId).orElseThrow();
        assertThat(stored.getFirstName()).isEqualTo("Ali");
        assertThat(stored.getTitle()).isEqualTo("Manager");
        assertThat(stored.getOwner().getId()).isEqualTo(owner.getId());
        assertThat(stored.getEmails()).extracting(e -> e.getAddress()).containsExactly("new@example.com");
        assertThat(stored.getPhones()).isEmpty();
        // The replaced rows are really gone, not left behind as orphans.
        assertThat(entityManager.createQuery("select count(e) from ContactEmail e", Long.class)
                .getSingleResult()).isEqualTo(1);
        assertThat(entityManager.createQuery("select count(p) from ContactPhone p", Long.class)
                .getSingleResult()).isZero();
    }

    @Test
    void aStrangerCannotUpdateTheContactAndItStaysIntact() {
        UpdateContactRequest request = new UpdateContactRequest("Hacked", "Name", null, null, null);

        assertThatThrownBy(() -> contactService.update(stranger.getId(), contactId, request))
                .isInstanceOf(ResourceNotFoundException.class);
        entityManager.flush();
        entityManager.clear();

        Contact stored = contactRepository.findById(contactId).orElseThrow();
        assertThat(stored.getFirstName()).isEqualTo("Old");
        assertThat(stored.getEmails()).hasSize(1);
        assertThat(stored.getPhones()).hasSize(1);
    }
}