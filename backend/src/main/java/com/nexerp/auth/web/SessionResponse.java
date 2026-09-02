package com.nexerp.auth.web;

import com.nexerp.auth.domain.Session;

import java.time.Instant;
import java.util.UUID;

public record SessionResponse(
        UUID id,
        String userAgent,
        String ipAddress,
        Instant createdAt,
        Instant lastUsedAt,
        Instant expiresAt
) {
    public static SessionResponse from(Session session) {
        return new SessionResponse(session.getId(), session.getUserAgent(), session.getIpAddress(),
                session.getCreatedAt(), session.getLastUsedAt(), session.getExpiresAt());
    }
}
