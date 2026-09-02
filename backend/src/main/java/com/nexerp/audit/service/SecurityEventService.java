package com.nexerp.audit.service;

import com.nexerp.audit.domain.SecurityEvent;
import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;
import com.nexerp.audit.repository.SecurityEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class SecurityEventService {

    private final SecurityEventRepository securityEventRepository;

    public SecurityEventService(SecurityEventRepository securityEventRepository) {
        this.securityEventRepository = securityEventRepository;
    }

    /**
     * Always commits in its own transaction, independent of the caller's.
     * A security signal (e.g. a failed login, a detected token replay) must
     * never disappear just because the surrounding request goes on to throw
     * and roll back - that would silently defeat the Security Center.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID userId, SecurityEventType eventType, SecurityEventResult result,
                        String ipAddress, String userAgent, String metadata) {
        securityEventRepository.save(new SecurityEvent(userId, eventType, result, ipAddress, userAgent, metadata));
    }
}
