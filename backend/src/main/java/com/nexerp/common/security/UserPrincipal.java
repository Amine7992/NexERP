package com.nexerp.common.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The authenticated principal for every request past the JWT filter. The
 * authority set is the user's effective permission codes (e.g. "users.view"),
 * read straight from the access token, which is what every
 * {@code @PreAuthorize("hasAuthority('...')")} check evaluates against.
 */
public class UserPrincipal extends User {

    private final UUID id;

    public UserPrincipal(UUID id, String email, Set<String> permissionCodes) {
        super(email, "", toAuthorities(permissionCodes));
        this.id = id;
    }

    private static Set<GrantedAuthority> toAuthorities(Set<String> permissionCodes) {
        return permissionCodes.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return getUsername();
    }
}
