package com.nexerp.audit.service;

import com.nexerp.audit.domain.SecurityEvent;
import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;
import com.nexerp.audit.repository.SecurityEventRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class SecurityEventService {

    private final SecurityEventRepository securityEventRepository;

    public SecurityEventService(SecurityEventRepository securityEventRepository) {
        this.securityEventRepository = securityEventRepository;
    }

    public void record(UUID userId, SecurityEventType eventType, SecurityEventResult result,
                        String ipAddress, String userAgent, String metadata) {
        securityEventRepository.save(new SecurityEvent(userId, eventType, result, ipAddress, userAgent, metadata));
    }
}
