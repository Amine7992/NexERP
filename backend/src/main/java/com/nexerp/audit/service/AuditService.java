package com.nexerp.audit.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.domain.AuditLog;
import com.nexerp.audit.domain.AuditStatus;
import com.nexerp.audit.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(UUID actorUserId, AuditAction action, String entityType, String entityId,
                        AuditStatus status, String ipAddress, String metadata) {
        auditLogRepository.save(new AuditLog(actorUserId, action, entityType, entityId, status, ipAddress, metadata));
    }

    public void recordSuccess(UUID actorUserId, AuditAction action, String entityType, String entityId, String ipAddress) {
        record(actorUserId, action, entityType, entityId, AuditStatus.SUCCESS, ipAddress, null);
    }
}
