package com.nexerp.security;

import com.nexerp.auth.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A single access-token is self-contained (permission codes are embedded as
 * claims - see JwtService's Javadoc), so this can generate a token for a
 * user that doesn't exist in the database at all and use it purely to prove
 * the permission gate on each endpoint behaves correctly: rejects an
 * unauthenticated call, rejects an authenticated call missing the required
 * permission, and lets an authenticated call WITH it reach the controller
 * (proven by getting something other than 401/403 back - typically 404,
 * since the referenced id is random and doesn't exist - rather than needing
 * to fully exercise each module's business logic, which its own service
 * tests already cover).
 *
 * This is the HTTP-level counterpart every module built this session was
 * missing: AuthFlowIntegrationTest proves the pattern works for users/auth,
 * but nothing previously proved a @PreAuthorize annotation on any of the
 * sales/purchases/finance/hr/production/logistics controllers was actually
 * present and spelled correctly, only that the service layer's own business
 * rules worked when called directly (bypassing Spring Security entirely).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PermissionEnforcementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    private record EndpointCheck(HttpMethod method, String pathTemplate, String requiredPermission) {
        String path() {
            return pathTemplate.replace("{id}", UUID.randomUUID().toString());
        }
    }

    static Stream<EndpointCheck> permissionGatedEndpoints() {
        return Stream.of(
                new EndpointCheck(HttpMethod.GET, "/api/v1/sales-orders", "sales.view"),
                new EndpointCheck(HttpMethod.POST, "/api/v1/sales-orders/{id}/cancel", "sales.cancel"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/purchase-orders", "purchases.view"),
                new EndpointCheck(HttpMethod.POST, "/api/v1/purchase-orders/{id}/approve", "purchases.approve"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/expenses", "finance.view"),
                new EndpointCheck(HttpMethod.POST, "/api/v1/expenses/{id}/mark-paid", "finance.create"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/finance/transactions", "finance.view"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/production-orders", "production.view"),
                new EndpointCheck(HttpMethod.POST, "/api/v1/production-orders/{id}/plan", "production.update"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/shipments", "logistics.view"),
                new EndpointCheck(HttpMethod.POST, "/api/v1/shipments/{id}/dispatch", "logistics.update"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/departments", "hr.view"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/employees", "hr.view"),
                new EndpointCheck(HttpMethod.GET, "/api/v1/employees/me", "hr.self.view"),
                new EndpointCheck(HttpMethod.POST, "/api/v1/hr/attendance/me/check-in", "hr.self.checkin")
        );
    }

    @ParameterizedTest
    @MethodSource("permissionGatedEndpoints")
    void withoutAToken_isRejected(EndpointCheck endpoint) throws Exception {
        mockMvc.perform(request(endpoint.method(), endpoint.path()))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @MethodSource("permissionGatedEndpoints")
    void withATokenMissingTheRequiredPermission_isForbidden(EndpointCheck endpoint) throws Exception {
        String token = tokenWithPermissions();

        mockMvc.perform(request(endpoint.method(), endpoint.path()).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource("permissionGatedEndpoints")
    void withATokenHoldingTheRequiredPermission_passesTheGate(EndpointCheck endpoint) throws Exception {
        String token = tokenWithPermissions(endpoint.requiredPermission());

        int result = mockMvc.perform(request(endpoint.method(), endpoint.path()).header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getStatus();

        org.assertj.core.api.Assertions.assertThat(result)
                .as("endpoint %s %s with permission %s should not be blocked by the permission gate",
                        endpoint.method(), endpoint.pathTemplate(), endpoint.requiredPermission())
                .isNotIn(401, 403);
    }

    @Test
    void notificationsAndSearch_requireOnlyAuthentication_notASpecificPermission() throws Exception {
        mockMvc.perform(request(HttpMethod.GET, "/api/v1/notifications"))
                .andExpect(status().isUnauthorized());

        String token = tokenWithPermissions();
        mockMvc.perform(request(HttpMethod.GET, "/api/v1/notifications").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(request(HttpMethod.GET, "/api/v1/search").param("q", "widget").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String tokenWithPermissions(String... permissions) {
        return jwtService.generateAccessToken(UUID.randomUUID(), "permcheck-" + UUID.randomUUID() + "@example.com",
                Set.of(permissions));
    }
}
