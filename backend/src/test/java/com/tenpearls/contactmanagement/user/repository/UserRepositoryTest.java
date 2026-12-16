package com.tenpearls.contactmanagement.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tenpearls.contactmanagement.user.entity.User;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data-access layer tests. They run against the in-memory H2 database, and every
 * test is rolled back afterwards, so tests never affect each other.
 */
@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByEmailReturnsTheSavedUser() {
        userRepository.save(new User("ali@example.com", null, "hash"));

        Optional<User> found = userRepository.findByEmail("ali@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isNotNull();
        assertThat(found.get().getPhone()).isNull();
        assertThat(found.get().getCreatedAt()).isNotNull();
    }

    @Test
    void findByPhoneReturnsTheSavedUser() {
        userRepository.save(new User(null, "+923001234567", "hash"));

        Optional<User> found = userRepository.findByPhone("+923001234567");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isNull();
    }

    @Test
    void existsChecksReportWhetherTheValueIsTaken() {
        userRepository.save(new User("sara@example.com", "+923009999999", "hash"));

        assertThat(userRepository.existsByEmail("sara@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("nobody@example.com")).isFalse();
        assertThat(userRepository.existsByPhone("+923009999999")).isTrue();
        assertThat(userRepository.existsByPhone("+920000000000")).isFalse();
    }

    @Test
    void duplicateEmailIsRejected() {
        userRepository.saveAndFlush(new User("same@example.com", null, "hash1"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(new User("same@example.com", null, "hash2")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void severalUsersWithoutAPhoneAreAllowed() {
        userRepository.saveAndFlush(new User("one@example.com", null, "hash"));
        userRepository.saveAndFlush(new User("two@example.com", null, "hash"));

        assertThat(userRepository.count()).isEqualTo(2);
    }

    @Test
    void findByIdForUpdateReturnsTheLockedUser() {
        User saved = userRepository.saveAndFlush(new User("lock@example.com", null, "hash"));

        Optional<User> found = userRepository.findByIdForUpdate(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("lock@example.com");
    }

    @Test
    void findByIdForUpdateReturnsNothingForAMissingUser() {
        assertThat(userRepository.findByIdForUpdate(999_999L)).isEmpty();
    }
}