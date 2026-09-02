package com.nexerp.rbac.web;

import com.nexerp.rbac.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('roles.view')")
    public List<RoleResponse> list() {
        return roleService.list().stream().map(RoleResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('roles.view')")
    public RoleResponse get(@PathVariable UUID id) {
        return RoleResponse.from(roleService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('roles.manage')")
    public ResponseEntity<RoleResponse> create(@Valid @RequestBody CreateRoleRequest request) {
        RoleResponse response = RoleResponse.from(
                roleService.create(request.name(), request.description(), request.permissionCodes()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('roles.manage')")
    public RoleResponse updatePermissions(@PathVariable UUID id, @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return RoleResponse.from(roleService.updatePermissions(id, request.permissionCodes()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('roles.manage')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        roleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
