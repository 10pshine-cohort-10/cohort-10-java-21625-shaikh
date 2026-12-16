package com.tenpearls.contactmanagement.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.auth.dto.AuthResponse;
import com.tenpearls.contactmanagement.auth.dto.LoginRequest;
import com.tenpearls.contactmanagement.auth.dto.RegisterRequest;
import com.tenpearls.contactmanagement.common.exception.ConflictException;
import com.tenpearls.contactmanagement.common.exception.InvalidCredentialsException;
import com.tenpearls.contactmanagement.security.JwtService;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    // ---------- register ----------

    @Test
    void registerWithEmailHashesThePasswordAndReturnsAToken() {
        when(userRepository.existsByEmail("ali@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("token-abc");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        AuthResponse response = authService.register(new RegisterRequest("  Ali@Example.com ", null, "password123"));

        assertThat(response.token()).isEqualTo("token-abc");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(86400L);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ali@example.com");
        assertThat(saved.getValue().getPhone()).isNull();
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
    }

    @Test
    void registerWithPhoneOnlyWorks() {
        when(userRepository.existsByPhone("+923001234567")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("token-abc");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        authService.register(new RegisterRequest(null, "+923001234567", "password123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isNull();
        assertThat(saved.getValue().getPhone()).isEqualTo("+923001234567");
    }

    @Test
    void registerWithTakenEmailIsRejected() {
        when(userRepository.existsByEmail("ali@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("ali@example.com", null, "password123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email is already registered");

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerWithTakenPhoneIsRejected() {
        when(userRepository.existsByPhone("+923001234567")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(null, "+923001234567", "password123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Phone number is already registered");

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void registerLosingARaceIsReportedAsConflict() {
        when(userRepository.existsByEmail("ali@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("ali@example.com", null, "password123")))
                .isInstanceOf(ConflictException.class);
    }

    // ---------- login ----------

    @Test
    void loginWithEmailReturnsAToken() {
        User user = existingUser("ali@example.com", null);
        when(userRepository.findByEmail("ali@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "stored-hash")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token-abc");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        AuthResponse response = authService.login(new LoginRequest(" Ali@Example.com ", "password123"));

        assertThat(response.token()).isEqualTo("token-abc");
    }

    @Test
    void loginWithPhoneReturnsAToken() {
        User user = existingUser(null, "+923001234567");
        when(userRepository.findByPhone("+923001234567")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "stored-hash")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token-abc");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        AuthResponse response = authService.login(new LoginRequest("+923001234567", "password123"));

        assertThat(response.token()).isEqualTo("token-abc");
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        User user = existingUser("ali@example.com", null);
        when(userRepository.findByEmail("ali@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-pass", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ali@example.com", "wrong-pass")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginForUnknownAccountIsRejectedAfterStillCheckingAHash() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "password123")))
                .isInstanceOf(InvalidCredentialsException.class);

        // A hash check still happens, so the response time does not reveal that the account is missing.
        verify(passwordEncoder).matches(eq("password123"), any());
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginWithPasswordOverTheBcryptLimitIsRejectedWithoutLookingUpTheUser() {
        // 40 characters, but 80 bytes in UTF-8, which is more than BCrypt can handle.
        String tooLong = "\u00e9".repeat(40);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ali@example.com", tooLong)))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(userRepository);
        verify(jwtService, never()).generateToken(any(User.class));
    }

    private User existingUser(String email, String phone) {
        User user = new User(email, phone, "stored-hash");
        ReflectionTestUtils.setField(user, "id", 7L);
        return user;
    }
}