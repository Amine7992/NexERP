package com.nexerp.audit.domain;

/**
 * Business/administrative actions recorded in the audit trail. Extended as
 * each module ships (e.g. PRODUCT_CREATED, ORDER_CANCELLED in later phases).
 */
public enum AuditAction {
    USER_CREATED,
    USER_UPDATED,
    USER_DEACTIVATED,
    USER_REACTIVATED,
    USER_DELETED,
    ROLE_ASSIGNED,
    ROLE_REMOVED,
    ROLE_CREATED,
    ROLE_DELETED,
    ROLE_PERMISSIONS_UPDATED
}
