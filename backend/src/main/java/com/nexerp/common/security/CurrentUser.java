package com.nexerp.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static Optional<UserPrincipal> get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return Optional.empty();
        }
        return Optional.of(principal);
    }

    public static Optional<UUID> id() {
        return get().map(UserPrincipal::getId);
    }

    /**
     * For code paths (like global search) that assemble results across
     * several permission domains in one response and need to check
     * per-section access explicitly, rather than gating the whole endpoint
     * with a single @PreAuthorize.
     */
    public static boolean hasAuthority(String code) {
        return get().map(p -> p.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(code))).orElse(false);
    }
}
