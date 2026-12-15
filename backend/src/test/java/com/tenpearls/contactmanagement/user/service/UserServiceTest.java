package com.tenpearls.contactmanagement.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.user.dto.UserResponse;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void getProfileReturnsTheUsersDetails() {
        User user = new User("ali@example.com", "+923001234567", "stored-hash");
        ReflectionTestUtils.setField(user, "id", 7L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getProfile(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.email()).isEqualTo("ali@example.com");
        assertThat(response.phone()).isEqualTo("+923001234567");
        assertThat(response.createdAt()).isNotNull();
    }

    @Test
    void getProfileForAMissingUserThrowsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getProfile(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found");
    }
}