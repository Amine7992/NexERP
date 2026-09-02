package com.nexerp.audit.web;

import com.nexerp.audit.domain.SecurityEvent;
import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;
import com.nexerp.audit.repository.SecurityEventRepository;
import com.nexerp.common.web.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** Backs the Security Center: sessions, failed logins, suspicious activity. */
@RestController
@PreAuthorize("hasAuthority('security.view')")
public class SecurityEventController {

    private final SecurityEventRepository securityEventRepository;

    public SecurityEventController(SecurityEventRepository securityEventRepository) {
        this.securityEventRepository = securityEventRepository;
    }

    @GetMapping("/api/v1/security-events")
    public PageResponse<SecurityEventResponse> list(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) SecurityEventType eventType,
            @RequestParam(required = false) SecurityEventResult result,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Specification<SecurityEvent> spec = Specification.allOf(
                userId == null ? null : (root, query, cb) -> cb.equal(root.get("userId"), userId),
                eventType == null ? null : (root, query, cb) -> cb.equal(root.get("eventType"), eventType),
                result == null ? null : (root, query, cb) -> cb.equal(root.get("result"), result),
                from == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from),
                to == null ? null : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), to)
        );

        return PageResponse.of(securityEventRepository.findAll(spec, pageable), SecurityEventResponse::from);
    }
}
