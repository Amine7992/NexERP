package com.nexerp.users.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.rbac.domain.Role;
import com.nexerp.rbac.repository.RoleRepository;
import com.nexerp.users.domain.User;
import com.nexerp.users.domain.UserStatus;
import com.nexerp.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class UserService {

    private static final Specification<User> NOT_DELETED =
            (root, query, cb) -> cb.isNull(root.get("deletedAt"));

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                        PasswordEncoder passwordEncoder, AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<User> list(String search, UserStatus status, Pageable pageable) {
        Specification<User> spec = Specification.allOf(
                NOT_DELETED,
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                (search == null || search.isBlank()) ? null : (root, query, cb) -> {
                    String like = "%" + search.toLowerCase() + "%";
                    return cb.or(
                            cb.like(cb.lower(root.get("email")), like),
                            cb.like(cb.lower(root.get("firstName")), like),
                            cb.like(cb.lower(root.get("lastName")), like)
                    );
                }
        );
        Page<User> page = userRepository.findAll(spec, pageable);
        // Populate `roles` on the already-managed entities before the transaction
        // closes - see findAllWithRolesByIdIn's Javadoc for why.
        userRepository.findAllWithRolesByIdIn(page.getContent().stream().map(User::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public User get(UUID id) {
        return userRepository.findByIdWithRoles(id)
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }

    public User create(String email, String rawPassword, String firstName, String lastName, Set<UUID> roleIds) {
        String normalizedEmail = email.toLowerCase();
        if (userRepository.existsByEmailAndDeletedAtIsNull(normalizedEmail)) {
            throw ApiException.conflict("A user with this email already exists");
        }
        User user = new User(normalizedEmail, passwordEncoder.encode(rawPassword), firstName, lastName);
        user.setRoles(resolveRoles(roleIds));
        User saved = userRepository.save(user);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.USER_CREATED, "User",
                saved.getId().toString(), null);
        return saved;
    }

    public User update(UUID id, String firstName, String lastName) {
        User user = get(id);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.USER_UPDATED, "User",
                id.toString(), null);
        return user;
    }

    public User assignRoles(UUID id, Set<UUID> roleIds) {
        User user = get(id);
        Set<Role> newRoles = resolveRoles(roleIds);

        for (Role role : newRoles) {
            if (!user.getRoles().contains(role)) {
                auditService.record(CurrentUser.id().orElse(null), AuditAction.ROLE_ASSIGNED, "User",
                        id.toString(), com.nexerp.audit.domain.AuditStatus.SUCCESS, null, role.getName());
            }
        }
        for (Role role : user.getRoles()) {
            if (!newRoles.contains(role)) {
                auditService.record(CurrentUser.id().orElse(null), AuditAction.ROLE_REMOVED, "User",
                        id.toString(), com.nexerp.audit.domain.AuditStatus.SUCCESS, null, role.getName());
            }
        }

        user.setRoles(newRoles);
        return user;
    }

    public User deactivate(UUID id) {
        User user = get(id);
        user.setStatus(UserStatus.INACTIVE);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.USER_DEACTIVATED, "User",
                id.toString(), null);
        return user;
    }

    public User reactivate(UUID id) {
        User user = get(id);
        user.setStatus(UserStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.USER_REACTIVATED, "User",
                id.toString(), null);
        return user;
    }

    private Set<Role> resolveRoles(Set<UUID> roleIds) {
        if (roleIds.isEmpty()) {
            return new HashSet<>();
        }
        var found = roleRepository.findAllById(roleIds);
        if (found.size() != roleIds.size()) {
            throw ApiException.badRequest("One or more role ids are invalid");
        }
        return new HashSet<>(found);
    }
}
