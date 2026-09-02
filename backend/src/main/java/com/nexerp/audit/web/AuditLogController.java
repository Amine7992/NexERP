package com.nexerp.audit.web;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.domain.AuditLog;
import com.nexerp.audit.domain.AuditStatus;
import com.nexerp.audit.repository.AuditLogRepository;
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

/**
 * Read-only access to the audit trail. Every filter here is applied as a
 * database predicate - the client never has to (and cannot) pull the full
 * table to filter client-side.
 */
@RestController
@PreAuthorize("hasAuthority('audit.view')")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/api/v1/audit-logs")
    public PageResponse<AuditLogResponse> list(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) AuditStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Specification<AuditLog> spec = Specification.allOf(
                userId == null ? null : (root, query, cb) -> cb.equal(root.get("userId"), userId),
                action == null ? null : (root, query, cb) -> cb.equal(root.get("action"), action),
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                from == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from),
                to == null ? null : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), to)
        );

        return PageResponse.of(auditLogRepository.findAll(spec, pageable), AuditLogResponse::from);
    }
}
