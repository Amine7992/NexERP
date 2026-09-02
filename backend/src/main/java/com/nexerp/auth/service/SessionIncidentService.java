package com.nexerp.auth.service;

import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;
import com.nexerp.audit.service.SecurityEventService;
import com.nexerp.auth.domain.Session;
import com.nexerp.auth.repository.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Handles the response to a detected refresh-token replay: revoke every
 * still-active session in the token family and record the incident. Runs in
 * its own transaction for the same reason LoginAttemptService does -
 * AuthService.refresh() throws right after calling this, which would
 * otherwise roll the revocation back along with the exception.
 */
@Service
public class SessionIncidentService {

    private final SessionRepository sessionRepository;
    private final SecurityEventService securityEventService;

    public SessionIncidentService(SessionRepository sessionRepository, SecurityEventService securityEventService) {
        this.sessionRepository = sessionRepository;
        this.securityEventService = securityEventService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamilyAndRecordReuse(UUID familyId, UUID userId, String ipAddress, String userAgent) {
        sessionRepository.findByFamilyIdAndRevokedAtIsNull(familyId).forEach(Session::revoke);
        securityEventService.record(userId, SecurityEventType.TOKEN_REUSE_DETECTED, SecurityEventResult.FAILURE,
                ipAddress, userAgent, null);
    }
}
