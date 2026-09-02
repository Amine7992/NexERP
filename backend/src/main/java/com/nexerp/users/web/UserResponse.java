package com.nexerp.users.web;

import com.nexerp.users.domain.User;
import com.nexerp.users.domain.UserStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        UserStatus status,
        Instant lastLoginAt,
        Instant createdAt,
        List<String> roles
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getRoles().stream().map(role -> role.getName()).sorted().toList()
        );
    }
}
