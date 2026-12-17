package com.tenpearls.contactmanagement.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.exception.FieldValidationException;
import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.user.dto.ChangePasswordRequest;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceChangePasswordTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void changesThePasswordWhenTheCurrentOneIsCorrect() {
        User user = existingUser();
        when(userRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-password-1", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password-2")).thenReturn("new-hash");

        userService.changePassword(7L, new ChangePasswordRequest("old-password-1", "new-password-2"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(user);
    }

    @Test
    void refusesAWrongCurrentPasswordAndKeepsTheOldHash() {
        User user = existingUser();
        when(userRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(
                7L, new ChangePasswordRequest("wrong-password", "new-password-2")))
                .isInstanceOfSatisfying(FieldValidationException.class, ex -> {
                    assertThat(ex.getField()).isEqualTo("currentPassword");
                    assertThat(ex.getMessage()).isEqualTo("Current password is incorrect");
                });

        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void refusesACurrentPasswordOverTheBcryptLimitWithoutHashing() {
        User user = existingUser();
        when(userRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(user));
        // 40 characters, but 80 bytes in UTF-8, which BCrypt cannot handle.
        String tooLong = "\u00e9".repeat(40);

        assertThatThrownBy(() -> userService.changePassword(
                7L, new ChangePasswordRequest(tooLong, "new-password-2")))
                .isInstanceOf(FieldValidationException.class);

        verify(passwordEncoder, never()).matches(any(), any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void aMissingUserIsReportedAsNotFound() {
        when(userRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.changePassword(
                99L, new ChangePasswordRequest("old-password-1", "new-password-2")))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).save(any(User.class));
    }

    private User existingUser() {
        User user = new User("ali@example.com", null, "old-hash");
        ReflectionTestUtils.setField(user, "id", 7L);
        return user;
    }
}