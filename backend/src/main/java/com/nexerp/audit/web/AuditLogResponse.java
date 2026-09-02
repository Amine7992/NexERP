package com.nexerp.audit.web;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.domain.AuditLog;
import com.nexerp.audit.domain.AuditStatus;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        UUID userId,
        AuditAction action,
        String entityType,
        String entityId,
        AuditStatus status,
        String ipAddress,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getUserId(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getStatus(), log.getIpAddress(), log.getCreatedAt());
    }
}
