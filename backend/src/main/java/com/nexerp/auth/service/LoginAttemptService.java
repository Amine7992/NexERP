package com.nexerp.auth.service;

import com.nexerp.users.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Persists the failed-login counter (and resulting lockout) in its own
 * transaction. AuthService.login() throws on a bad password, which rolls
 * back its own transaction - if this update ran inside that same
 * transaction, the failed attempt would never actually be recorded and
 * lockout would never trigger.
 */
@Service
public class LoginAttemptService {

    private final UserRepository userRepository;

    public LoginAttemptService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedAttempt(UUID userId, int lockAfterAttempts) {
        userRepository.findById(userId).ifPresent(user -> user.recordFailedLogin(lockAfterAttempts));
    }
}
