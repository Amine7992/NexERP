package com.nexerp.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexerp.auth.ratelimit.LoginRateLimiter;
import com.nexerp.auth.repository.SessionRepository;
import com.nexerp.rbac.domain.Permission;
import com.nexerp.rbac.domain.Role;
import com.nexerp.rbac.repository.PermissionRepository;
import com.nexerp.rbac.repository.RoleRepository;
import com.nexerp.testsupport.TestDataCleaner;
import com.nexerp.users.domain.User;
import com.nexerp.users.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end verification of the actual security model over real HTTP calls:
 * login success/failure, that a missing/insufficient token is rejected
 * before reaching business logic, and that refresh-token rotation +
 * replay detection behave as designed. This is the load-bearing test suite
 * for "never trust the frontend" - it proves enforcement happens server-side.
 *
 * Deliberately NOT wrapped in a test-managed @Transactional: the refresh
 * rotation test relies on each MockMvc call committing its own transaction,
 * the same as separate real HTTP requests would in production. A shared,
 * never-committed test transaction would hide session rows written by one
 * call from the REQUIRES_NEW transaction another call opens, which does not
 * reflect how the app actually behaves outside the test. State is reset
 * manually in tearDown() instead.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    private static final String RAW_PASSWORD = "Passw0rd!";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PermissionRepository permissionRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private SessionRepository sessionRepository;
    @Autowired
    private TestDataCleaner testDataCleaner;

    // Redis isn't available in the test environment; the rate limiter isn't
    // what this suite is verifying, so it's stubbed out rather than faked.
    @MockitoBean
    private LoginRateLimiter loginRateLimiter;

    private User userWithPermission;
    private User userWithoutPermission;

    @BeforeEach
    void seedUsersAndRoles() {
        Permission usersView = permissionRepository.save(new Permission("users.view", "users", "View users"));

        Role viewerRole = roleRepository.save(new Role("TEST_VIEWER", "test role with users.view", false));
        viewerRole.setPermissions(Set.of(usersView));
        // save() above already committed and detached viewerRole (no ambient
        // transaction here - see the class-level Javadoc); re-save to merge
        // the permission association into the role_permissions join table.
        viewerRole = roleRepository.save(viewerRole);

        Role emptyRole = roleRepository.save(new Role("TEST_EMPTY", "test role with no permissions", false));

        userWithPermission = new User("viewer@nexerp.test", passwordEncoder.encode(RAW_PASSWORD), "Viewer", "User");
        userWithPermission.setRoles(Set.of(viewerRole));
        userRepository.save(userWithPermission);

        userWithoutPermission = new User("plain@nexerp.test", passwordEncoder.encode(RAW_PASSWORD), "Plain", "User");
        userWithoutPermission.setRoles(Set.of(emptyRole));
        userRepository.save(userWithoutPermission);
    }

    @AfterEach
    void tearDown() {
        testDataCleaner.deleteAuthAndRbacData();
    }

    @Test
    void loginWithWrongPassword_returnsUnauthorizedWithGenericMessage() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload("viewer@nexerp.test", "wrong-password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void loginWithCorrectPassword_returnsAccessAndRefreshTokens() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload("viewer@nexerp.test", RAW_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void protectedEndpoint_withoutToken_isRejected() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void protectedEndpoint_withTokenButMissingPermission_isForbidden() throws Exception {
        String accessToken = login("plain@nexerp.test");

        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void protectedEndpoint_withTokenAndPermission_succeeds() throws Exception {
        String accessToken = login("viewer@nexerp.test");

        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
    }

    @Test
    void refreshToken_rotatesOnUse_andRejectsReuseOfTheOldToken() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload("viewer@nexerp.test", RAW_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String firstRefreshToken = objectMapper.readTree(body).get("refreshToken").asText();

        String secondRefreshBody = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshPayload(firstRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").value(org.hamcrest.Matchers.not(firstRefreshToken)))
                .andReturn().getResponse().getContentAsString();
        String secondRefreshToken = objectMapper.readTree(secondRefreshBody).get("refreshToken").asText();
        assertThat(secondRefreshToken).isNotEqualTo(firstRefreshToken);

        // Replaying the now-rotated-out first token must be rejected, and must
        // revoke the whole family - including the second token issued above.
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshPayload(firstRefreshToken))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshPayload(secondRefreshToken))))
                .andExpect(status().isUnauthorized());

        assertThat(sessionRepository.findByUserIdAndRevokedAtIsNullAndExpiresAtAfter(
                userWithPermission.getId(), java.time.Instant.now())).isEmpty();
    }

    private String login(String email) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload(email, RAW_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }

    private record LoginPayload(String email, String password) {
    }

    private record RefreshPayload(String refreshToken) {
    }
}
