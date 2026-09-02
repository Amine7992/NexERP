package com.nexerp.rbac.web;

import com.nexerp.rbac.domain.Permission;

import java.util.UUID;

public record PermissionResponse(UUID id, String code, String module, String description) {
    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(permission.getId(), permission.getCode(), permission.getModule(),
                permission.getDescription());
    }
}
