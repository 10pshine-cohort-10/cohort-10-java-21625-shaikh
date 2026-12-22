package com.tenpearls.contactmanagement.contact.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

/**
 * The service escapes "[" as "\[". This checks the database accepts that and treats it as an
 * ordinary character. (H2 never treats [ as a wildcard, so the real wildcard behaviour of SQL
 * Server is checked by hand, as described in the pull request.)
 */
@SpringBootTest
@Transactional
class ContactRepositoryBracketSearchTest {

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anEscapedOpeningBracketMatchesOnlyNamesThatReallyContainIt() {
        User owner = userRepository.saveAndFlush(new User("owner@example.com", null, "hash"));
        contactRepository.save(new Contact(owner, "Ali[ab]", "Khan", null));
        contactRepository.save(new Contact(owner, "Alib", "Noor", null));
        contactRepository.flush();
        entityManager.clear();

        Page<Contact> found = contactRepository.search(owner.getId(), "%\\[ab]%",
                PageRequest.of(0, 10, Sort.by("lastName")));

        assertThat(found.getContent()).extracting(Contact::getLastName).containsExactly("Khan");
    }
}
