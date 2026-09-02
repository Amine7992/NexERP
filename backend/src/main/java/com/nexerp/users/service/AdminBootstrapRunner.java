package com.nexerp.users.service;

import com.nexerp.rbac.domain.Role;
import com.nexerp.rbac.repository.RoleRepository;
import com.nexerp.users.domain.User;
import com.nexerp.users.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;

/**
 * Creates the first SUPER_ADMIN account on an empty database, since every
 * other way to create a user requires an authenticated user with
 * users.create - without this there would be no way to ever log in.
 *
 * Only ever acts when the users table is empty, so it is a no-op after the
 * very first startup. If no bootstrap password is supplied via environment,
 * a random one is generated and printed to the log exactly once - it is
 * never written to a file, migration, or seed data, and cannot be recovered
 * from the database (only its BCrypt hash is stored).
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);
    private static final String SUPER_ADMIN_ROLE = "SUPER_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapEmail;
    private final String bootstrapPassword;

    public AdminBootstrapRunner(UserRepository userRepository, RoleRepository roleRepository,
                                 PasswordEncoder passwordEncoder,
                                 @Value("${app.bootstrap.admin-email:admin@nexerp.local}") String bootstrapEmail,
                                 @Value("${app.bootstrap.admin-password:}") String bootstrapPassword) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapEmail = bootstrapEmail;
        this.bootstrapPassword = bootstrapPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }

        Role superAdmin = roleRepository.findByName(SUPER_ADMIN_ROLE).orElse(null);
        if (superAdmin == null) {
            log.warn("SUPER_ADMIN role not found - skipping admin bootstrap (have migrations run yet?)");
            return;
        }

        String rawPassword = bootstrapPassword.isBlank() ? generateRandomPassword() : bootstrapPassword;

        User admin = new User(bootstrapEmail.toLowerCase(), passwordEncoder.encode(rawPassword),
                "System", "Administrator");
        admin.setRoles(Set.of(superAdmin));
        userRepository.save(admin);

        if (bootstrapPassword.isBlank()) {
            log.warn("""

                    ================================================================
                    Bootstrap SUPER_ADMIN account created.
                      email:    {}
                      password: {}
                    This password is shown ONLY this once and is not recoverable -
                    log in now and change it, or set ADMIN_BOOTSTRAP_PASSWORD before
                    first startup in real environments.
                    ================================================================""",
                    admin.getEmail(), rawPassword);
        } else {
            log.info("Bootstrap SUPER_ADMIN account created for {}", admin.getEmail());
        }
    }

    private String generateRandomPassword() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
