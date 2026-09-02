package com.nexerp.testsupport;

import com.nexerp.auth.repository.SessionRepository;
import com.nexerp.rbac.repository.PermissionRepository;
import com.nexerp.rbac.repository.RoleRepository;
import com.nexerp.users.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;

/**
 * Test-only helper that wipes auth/RBAC test data between test methods.
 * Deliberately a real Spring bean (not inline test code) so its @Transactional
 * is genuinely AOP-proxied and commits for real - tests that need each MockMvc
 * call to behave like an independent, already-committed HTTP request (see
 * AuthFlowIntegrationTest) cannot wrap themselves in a test-managed,
 * never-committed transaction, so cleanup can't rely on rollback either.
 */
@Component
public class TestDataCleaner {

    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public TestDataCleaner(SessionRepository sessionRepository, UserRepository userRepository,
                            RoleRepository roleRepository, PermissionRepository permissionRepository) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Transactional
    public void deleteAuthAndRbacData() {
        sessionRepository.deleteAll();
        // Clear the many-to-many join rows via the owning side before deleting
        // the rows they reference, since the test schema (Hibernate
        // create-drop) doesn't carry the migration's ON DELETE CASCADE.
        userRepository.findAll().forEach(user -> user.setRoles(new HashSet<>()));
        userRepository.flush();
        userRepository.deleteAll();
        roleRepository.findAll().forEach(role -> role.setPermissions(new HashSet<>()));
        roleRepository.flush();
        roleRepository.deleteAll();
        permissionRepository.deleteAll();
    }
}
