package com.nexerp.auth.web;

import com.nexerp.auth.service.AuthService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        AuthService.AuthResult result = authService.login(
                request.email(), request.password(), clientIp(httpRequest), userAgent(httpRequest));
        return TokenResponse.of(result.accessToken(), result.refreshToken(), result.expiresIn());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
        AuthService.AuthResult result = authService.refresh(
                request.refreshToken(), clientIp(httpRequest), userAgent(httpRequest));
        return TokenResponse.of(result.accessToken(), result.refreshToken(), result.expiresIn());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
        authService.logout(request.refreshToken(), clientIp(httpRequest), userAgent(httpRequest));
    }

    @GetMapping("/sessions")
    public List<SessionResponse> mySessions() {
        UUID userId = CurrentUser.id().orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        return authService.listActiveSessions(userId).stream().map(SessionResponse::from).toList();
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(@PathVariable UUID id) {
        UUID userId = CurrentUser.id().orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        authService.revokeSession(userId, id);
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String userAgent(HttpServletRequest request) {
        return request.getHeader("User-Agent");
    }
}
