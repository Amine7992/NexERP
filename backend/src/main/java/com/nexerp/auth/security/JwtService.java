package com.nexerp.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Issues and validates short-lived stateless access tokens. The user's
 * effective permission codes are embedded as a claim so every request can be
 * authorized without a database round trip; this is why the access token
 * lifetime is kept short (default 15 min) - a revoked permission takes at
 * most that long to take effect, which is the deliberate trade-off.
 */
@Component
public class JwtService {

    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_PERMISSIONS = "perms";

    private final SecretKey key;
    private final Duration accessTokenTtl;

    public JwtService(
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.access-token-expiration-minutes}") long accessTokenExpirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtl = Duration.ofMinutes(accessTokenExpirationMinutes);
    }

    public String generateAccessToken(UUID userId, String email, Set<String> permissionCodes) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_PERMISSIONS, permissionCodes)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(key)
                .compact();
    }

    public long accessTokenTtlSeconds() {
        return accessTokenTtl.getSeconds();
    }

    /**
     * @throws JwtException if the token is malformed, expired, or has an invalid signature.
     */
    public DecodedToken parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        @SuppressWarnings("unchecked")
        Set<String> permissions = ((java.util.List<String>) claims.get(CLAIM_PERMISSIONS, java.util.List.class))
                .stream().collect(Collectors.toUnmodifiableSet());
        return new DecodedToken(UUID.fromString(claims.getSubject()), claims.get(CLAIM_EMAIL, String.class), permissions);
    }

    public record DecodedToken(UUID userId, String email, Set<String> permissions) {
    }
}
