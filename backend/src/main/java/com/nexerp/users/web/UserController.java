package com.nexerp.users.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.users.domain.UserStatus;
import com.nexerp.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('users.view')")
    public PageResponse<UserResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserStatus status,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(userService.list(search, status, pageable), UserResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('users.view')")
    public UserResponse get(@PathVariable UUID id) {
        return UserResponse.from(userService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('users.create')")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = UserResponse.from(userService.create(
                request.email(), request.password(), request.firstName(), request.lastName(), request.roleIds()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('users.update')")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return UserResponse.from(userService.update(id, request.firstName(), request.lastName()));
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('users.update')")
    public UserResponse assignRoles(@PathVariable UUID id, @Valid @RequestBody AssignRolesRequest request) {
        return UserResponse.from(userService.assignRoles(id, request.roleIds()));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('users.delete')")
    public UserResponse deactivate(@PathVariable UUID id) {
        return UserResponse.from(userService.deactivate(id));
    }

    @PostMapping("/{id}/reactivate")
    @PreAuthorize("hasAuthority('users.update')")
    public UserResponse reactivate(@PathVariable UUID id) {
        return UserResponse.from(userService.reactivate(id));
    }
}
