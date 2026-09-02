package com.nexerp.auth.service;

import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;
import com.nexerp.audit.service.SecurityEventService;
import com.nexerp.auth.domain.Session;
import com.nexerp.auth.ratelimit.LoginRateLimiter;
import com.nexerp.auth.repository.SessionRepository;
import com.nexerp.auth.security.JwtService;
import com.nexerp.auth.security.RefreshTokenGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.users.domain.User;
import com.nexerp.users.domain.UserStatus;
import com.nexerp.users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private static final int LOCK_AFTER_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final LoginRateLimiter loginRateLimiter;
    private final SecurityEventService securityEventService;
    private final LoginAttemptService loginAttemptService;
    private final SessionIncidentService sessionIncidentService;
    private final Duration refreshTokenTtl;

    public AuthService(UserRepository userRepository, SessionRepository sessionRepository,
                        PasswordEncoder passwordEncoder, JwtService jwtService,
                        RefreshTokenGenerator refreshTokenGenerator, LoginRateLimiter loginRateLimiter,
                        SecurityEventService securityEventService, LoginAttemptService loginAttemptService,
                        SessionIncidentService sessionIncidentService,
                        @Value("${app.security.jwt.refresh-token-expiration-days}") long refreshTokenExpirationDays) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.loginRateLimiter = loginRateLimiter;
        this.securityEventService = securityEventService;
        this.loginAttemptService = loginAttemptService;
        this.sessionIncidentService = sessionIncidentService;
        this.refreshTokenTtl = Duration.ofDays(refreshTokenExpirationDays);
    }

    public record AuthResult(String accessToken, String refreshToken, long expiresIn) {
    }

    public AuthResult login(String email, String rawPassword, String ipAddress, String userAgent) {
        String normalizedEmail = email.toLowerCase();
        loginRateLimiter.checkAndIncrement(ipAddress, normalizedEmail);

        User user = userRepository.findByEmailAndDeletedAtIsNull(normalizedEmail).orElse(null);
        if (user == null) {
            securityEventService.record(null, SecurityEventType.LOGIN_FAILED, SecurityEventResult.FAILURE,
                    ipAddress, userAgent, "unknown email");
            throw ApiException.unauthorized("Invalid email or password");
        }

        if (user.getStatus() == UserStatus.LOCKED) {
            securityEventService.record(user.getId(), SecurityEventType.LOGIN_FAILED, SecurityEventResult.FAILURE,
                    ipAddress, userAgent, "account locked");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_LOCKED",
                    "This account is locked due to repeated failed login attempts");
        }

        if (user.getStatus() != UserStatus.ACTIVE || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            loginAttemptService.recordFailedAttempt(user.getId(), LOCK_AFTER_ATTEMPTS);
            securityEventService.record(user.getId(), SecurityEventType.LOGIN_FAILED, SecurityEventResult.FAILURE,
                    ipAddress, userAgent, null);
            throw ApiException.unauthorized("Invalid email or password");
        }

        user.recordSuccessfulLogin();
        AuthResult result = issueTokenPair(user, UUID.randomUUID(), ipAddress, userAgent);
        securityEventService.record(user.getId(), SecurityEventType.LOGIN_SUCCESS, SecurityEventResult.SUCCESS,
                ipAddress, userAgent, null);
        return result;
    }

    public AuthResult refresh(String rawRefreshToken, String ipAddress, String userAgent) {
        String hash = refreshTokenGenerator.hash(rawRefreshToken);
        Session session = sessionRepository.findByRefreshTokenHash(hash).orElse(null);

        if (session == null) {
            throw ApiException.unauthorized("Invalid refresh token");
        }

        if (session.isRevoked()) {
            // Reuse of an already-rotated-out token: treat as possible theft and
            // kill every active session in the family.
            sessionIncidentService.revokeFamilyAndRecordReuse(session.getFamilyId(), session.getUserId(),
                    ipAddress, userAgent);
            throw ApiException.unauthorized("Invalid refresh token");
        }

        if (session.isExpired()) {
            throw ApiException.unauthorized("Refresh token expired");
        }

        User user = userRepository.findById(session.getUserId())
                .filter(u -> !u.isDeleted() && u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> ApiException.unauthorized("Account is no longer active"));

        session.revoke();
        AuthResult result = issueTokenPair(user, session.getFamilyId(), ipAddress, userAgent);
        securityEventService.record(user.getId(), SecurityEventType.TOKEN_REFRESHED, SecurityEventResult.SUCCESS,
                ipAddress, userAgent, null);
        return result;
    }

    public void logout(String rawRefreshToken, String ipAddress, String userAgent) {
        String hash = refreshTokenGenerator.hash(rawRefreshToken);
        sessionRepository.findByRefreshTokenHash(hash).ifPresent(session -> {
            session.revoke();
            securityEventService.record(session.getUserId(), SecurityEventType.LOGOUT, SecurityEventResult.SUCCESS,
                    ipAddress, userAgent, null);
        });
    }

    @Transactional(readOnly = true)
    public List<Session> listActiveSessions(UUID userId) {
        return sessionRepository.findByUserIdAndRevokedAtIsNullAndExpiresAtAfter(userId, Instant.now());
    }

    public void revokeSession(UUID userId, UUID sessionId) {
        Session session = sessionRepository.findById(sessionId)
                .filter(s -> s.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Session not found"));
        session.revoke();
    }

    private AuthResult issueTokenPair(User user, UUID familyId, String ipAddress, String userAgent) {
        String rawRefreshToken = refreshTokenGenerator.generate();
        Session session = new Session(user.getId(), refreshTokenGenerator.hash(rawRefreshToken), familyId,
                userAgent, ipAddress, Instant.now().plus(refreshTokenTtl));
        sessionRepository.save(session);

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.effectivePermissionCodes());
        return new AuthResult(accessToken, rawRefreshToken, jwtService.accessTokenTtlSeconds());
    }
}
