package com.nexerp.audit.web;

import com.nexerp.audit.domain.SecurityEvent;
import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;

import java.time.Instant;
import java.util.UUID;

public record SecurityEventResponse(
        UUID id,
        UUID userId,
        SecurityEventType eventType,
        SecurityEventResult result,
        String ipAddress,
        String userAgent,
        Instant createdAt
) {
    public static SecurityEventResponse from(SecurityEvent event) {
        return new SecurityEventResponse(event.getId(), event.getUserId(), event.getEventType(),
                event.getResult(), event.getIpAddress(), event.getUserAgent(), event.getCreatedAt());
    }
}
