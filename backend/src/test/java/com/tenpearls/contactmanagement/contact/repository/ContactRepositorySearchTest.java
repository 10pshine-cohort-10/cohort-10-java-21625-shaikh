package com.tenpearls.contactmanagement.contact.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

/** Listing and searching contacts, against the in-memory H2 database (rolled back after each test). */
@SpringBootTest
@Transactional
class ContactRepositorySearchTest {

    private static final Pageable BY_NAME = PageRequest.of(0, 10, Sort.by("lastName", "firstName", "id"));

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User owner;

    @BeforeEach
    void seed() {
        owner = userRepository.saveAndFlush(new User("owner@example.com", null, "hash"));
        User other = userRepository.saveAndFlush(new User("other@example.com", null, "hash"));
        save(owner, "Ali", "Khan");
        save(owner, "Sara", "Ahmed");
        save(owner, "Alia", "Noor");
        save(other, "Ali", "Raza");
        contactRepository.flush();
        entityManager.clear();
    }

    private void save(User user, String firstName, String lastName) {
        contactRepository.save(new Contact(user, firstName, lastName, null));
    }

    @Test
    void findByOwnerIdReturnsOnlyTheOwnersContactsOnePageAtATimeInOrder() {
        Pageable firstPage = PageRequest.of(0, 2, Sort.by("lastName", "firstName", "id"));
        Pageable secondPage = PageRequest.of(1, 2, Sort.by("lastName", "firstName", "id"));

        Page<Contact> page1 = contactRepository.findByOwnerId(owner.getId(), firstPage);
        Page<Contact> page2 = contactRepository.findByOwnerId(owner.getId(), secondPage);

        assertThat(page1.getTotalElements()).isEqualTo(3);
        assertThat(page1.getTotalPages()).isEqualTo(2);
        assertThat(page1.getContent()).extracting(Contact::getLastName).containsExactly("Ahmed", "Khan");
        assertThat(page2.getContent()).extracting(Contact::getLastName).containsExactly("Noor");
    }

    @Test
    void searchMatchesInsideTheFirstNameIgnoringCaseAndNeverReturnsOtherUsersContacts() {
        Page<Contact> found = contactRepository.search(owner.getId(), "%ali%", BY_NAME);

        // "Ali Raza" belongs to somebody else, so only Ali Khan and Alia Noor are returned.
        assertThat(found.getContent()).extracting(Contact::getLastName).containsExactly("Khan", "Noor");
    }

    @Test
    void searchMatchesTheLastName() {
        Page<Contact> found = contactRepository.search(owner.getId(), "%ahm%", BY_NAME);

        assertThat(found.getContent()).extracting(Contact::getFirstName).containsExactly("Sara");
    }

    @Test
    void searchMatchesTheFullName() {
        Page<Contact> found = contactRepository.search(owner.getId(), "%ali kh%", BY_NAME);

        assertThat(found.getContent()).extracting(Contact::getLastName).containsExactly("Khan");
    }

    @Test
    void searchWithNoMatchIsEmpty() {
        Page<Contact> found = contactRepository.search(owner.getId(), "%zzz%", BY_NAME);

        assertThat(found.getContent()).isEmpty();
        assertThat(found.getTotalElements()).isZero();
    }

    @Test
    void anEscapedPercentSignIsMatchedAsAnOrdinaryCharacter() {
        save(owner, "Mary", "50%Off");
        save(owner, "Mark", "500Off");
        contactRepository.flush();
        entityManager.clear();

        // Pattern "%50\%%": contains "50", then a real percent sign.
        Page<Contact> found = contactRepository.search(owner.getId(), "%50\\%%", BY_NAME);

        assertThat(found.getContent()).extracting(Contact::getFirstName).containsExactly("Mary");
    }
}
