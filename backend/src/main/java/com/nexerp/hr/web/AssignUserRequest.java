package com.nexerp.hr.web;

import java.util.UUID;

/** userId may be null to unlink the employee from any login account. */
public record AssignUserRequest(UUID userId) {
}
