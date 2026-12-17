package com.tenpearls.contactmanagement.user.dto;

import com.tenpearls.contactmanagement.user.entity.User;
import java.time.Instant;

/**
 * What the API shows about a user. It deliberately has no password or hash field,
 * so they can never be returned by mistake.
 */
public record UserResponse(Long id, String email, String phone, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getPhone(), user.getCreatedAt());
    }
}