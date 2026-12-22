package com.tenpearls.contactmanagement.contact.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ContactRepositoryCountTest {

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void countsOnlyTheContactsOfTheGivenOwner() {
        User owner = userRepository.saveAndFlush(new User("owner@example.com", null, "hash"));
        User other = userRepository.saveAndFlush(new User("other@example.com", null, "hash"));
        contactRepository.save(new Contact(owner, "Ali", "Khan", null));
        contactRepository.save(new Contact(owner, "Sara", "Ahmed", null));
        contactRepository.save(new Contact(other, "Omar", "Farooq", null));
        contactRepository.flush();

        assertThat(contactRepository.countByOwnerId(owner.getId())).isEqualTo(2);
        assertThat(contactRepository.countByOwnerId(other.getId())).isEqualTo(1);
    }
}
