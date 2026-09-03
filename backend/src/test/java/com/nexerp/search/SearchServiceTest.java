package com.nexerp.search;

import com.nexerp.common.security.UserPrincipal;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.repository.CustomerRepository;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.repository.ProductRepository;
import com.nexerp.search.service.SearchService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the part of global search that actually matters for security:
 * a category only ever appears in the results if the caller holds that
 * module's view permission, even when a matching row genuinely exists.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SearchServiceTest {

    @Autowired
    private SearchService searchService;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private CustomerRepository customerRepository;

    private String searchTerm;

    @BeforeEach
    void seed() {
        searchTerm = "Zephyr-" + UUID.randomUUID().toString().substring(0, 8);
        productRepository.save(new Product("SKU-" + UUID.randomUUID(), searchTerm + " Widget", null, null, "unit",
                BigDecimal.ONE, BigDecimal.TEN, 0));
        customerRepository.save(new Customer(searchTerm + " Corp", null, null));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWith(String... permissions) {
        UserPrincipal principal = new UserPrincipal(UUID.randomUUID(), "searcher@example.com", Set.of(permissions));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    void search_onlyReturnsCategoriesTheCallerCanView() {
        authenticateWith("inventory.view");

        var results = searchService.search(searchTerm);

        assertThat(results).anyMatch(r -> r.type().equals("PRODUCT"));
        assertThat(results).noneMatch(r -> r.type().equals("CUSTOMER"));
    }

    @Test
    void search_withBothPermissions_returnsBothCategories() {
        authenticateWith("inventory.view", "sales.view");

        var results = searchService.search(searchTerm);

        assertThat(results).anyMatch(r -> r.type().equals("PRODUCT"));
        assertThat(results).anyMatch(r -> r.type().equals("CUSTOMER"));
    }

    @Test
    void search_withNoPermissions_returnsNothing() {
        authenticateWith();

        var results = searchService.search(searchTerm);

        assertThat(results).isEmpty();
    }

    @Test
    void search_withBlankQuery_returnsNothingWithoutQueryingAnything() {
        authenticateWith("inventory.view", "sales.view");

        assertThat(searchService.search("")).isEmpty();
        assertThat(searchService.search(null)).isEmpty();
    }
}
