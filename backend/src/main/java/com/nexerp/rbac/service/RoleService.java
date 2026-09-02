package com.nexerp.rbac.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.rbac.domain.Permission;
import com.nexerp.rbac.domain.Role;
import com.nexerp.rbac.repository.PermissionRepository;
import com.nexerp.rbac.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AuditService auditService;

    public RoleService(RoleRepository roleRepository, PermissionRepository permissionRepository,
                        AuditService auditService) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Role> list() {
        return roleRepository.findAllWithPermissions();
    }

    @Transactional(readOnly = true)
    public Role get(UUID id) {
        return roleRepository.findByIdWithPermissions(id).orElseThrow(() -> ApiException.notFound("Role not found"));
    }

    public Role create(String name, String description, Set<String> permissionCodes) {
        if (roleRepository.existsByName(name)) {
            throw ApiException.conflict("A role named '" + name + "' already exists");
        }
        Role role = new Role(name, description, false);
        role.setPermissions(resolvePermissions(permissionCodes));
        Role saved = roleRepository.save(role);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.ROLE_CREATED, "Role",
                saved.getId().toString(), null);
        return saved;
    }

    public Role updatePermissions(UUID id, Set<String> permissionCodes) {
        Role role = get(id);
        role.setPermissions(resolvePermissions(permissionCodes));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.ROLE_PERMISSIONS_UPDATED, "Role",
                role.getId().toString(), null);
        return role;
    }

    public void delete(UUID id) {
        Role role = get(id);
        if (role.isSystem()) {
            throw ApiException.forbidden("System roles cannot be deleted");
        }
        roleRepository.delete(role);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.ROLE_DELETED, "Role", id.toString(), null);
    }

    private Set<Permission> resolvePermissions(Set<String> permissionCodes) {
        if (permissionCodes.isEmpty()) {
            return new HashSet<>();
        }
        List<Permission> found = permissionRepository.findByCodeIn(permissionCodes);
        if (found.size() != permissionCodes.size()) {
            throw ApiException.badRequest("One or more permission codes are invalid");
        }
        return new HashSet<>(found);
    }
}
