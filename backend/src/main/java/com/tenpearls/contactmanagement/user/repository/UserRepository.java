package com.tenpearls.contactmanagement.user.repository;

import com.tenpearls.contactmanagement.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Database access for users. Spring Data builds the implementation from these
 * method names, so there is no SQL to write.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);
}