package com.nexerp.auth.ratelimit;

import com.nexerp.common.exception.ApiException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Fixed-window brute-force guard for authentication endpoints, backed by
 * Redis so it works correctly across multiple backend instances. Keyed by
 * client IP + the email being attempted, so one abusive IP can't lock out
 * unrelated accounts and one targeted account can't be hammered from a
 * single source without tripping the limit quickly.
 */
@Component
public class LoginRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(5);
    private static final long MAX_ATTEMPTS = 10;

    private final StringRedisTemplate redisTemplate;

    public LoginRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void checkAndIncrement(String ipAddress, String email) {
        String key = "ratelimit:auth:" + ipAddress + ":" + email.toLowerCase();
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, WINDOW);
        }
        if (count != null && count > MAX_ATTEMPTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS",
                    "Too many attempts. Try again in a few minutes.");
        }
    }
}
