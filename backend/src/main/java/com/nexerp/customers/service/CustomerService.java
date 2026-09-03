package com.nexerp.customers.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.domain.CustomerAddress;
import com.nexerp.customers.domain.CustomerStatus;
import com.nexerp.customers.repository.CustomerRepository;
import com.nexerp.customers.web.AddressRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CustomerService {

    private static final Specification<Customer> NOT_DELETED =
            (root, query, cb) -> cb.isNull(root.get("deletedAt"));

    private final CustomerRepository customerRepository;
    private final AuditService auditService;

    public CustomerService(CustomerRepository customerRepository, AuditService auditService) {
        this.customerRepository = customerRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Customer> list(String search, CustomerStatus status, Pageable pageable) {
        Specification<Customer> spec = Specification.allOf(
                NOT_DELETED,
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                (search == null || search.isBlank()) ? null : (root, query, cb) ->
                        cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%")
        );
        Page<Customer> page = customerRepository.findAll(spec, pageable);
        customerRepository.findAllWithAddressesByIdIn(page.getContent().stream().map(Customer::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public Customer get(UUID id) {
        return customerRepository.findByIdWithAddresses(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
    }

    public Customer create(String name, String email, String phone, List<AddressRequest> addresses) {
        Customer customer = new Customer(name, email, phone);
        customer.replaceAddresses(toEntities(customer, addresses));
        Customer saved = customerRepository.save(customer);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.CUSTOMER_CREATED, "Customer",
                saved.getId().toString(), null);
        return saved;
    }

    public Customer update(UUID id, String name, String email, String phone, CustomerStatus status,
                            List<AddressRequest> addresses) {
        Customer customer = get(id);
        customer.setName(name);
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setStatus(status);
        customer.replaceAddresses(toEntities(customer, addresses));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.CUSTOMER_UPDATED, "Customer",
                id.toString(), null);
        return customer;
    }

    public void delete(UUID id) {
        Customer customer = get(id);
        customer.markDeleted();
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.CUSTOMER_DELETED, "Customer",
                id.toString(), null);
    }

    private List<CustomerAddress> toEntities(Customer customer, List<AddressRequest> addresses) {
        return addresses.stream()
                .map(a -> new CustomerAddress(customer, a.line1(), a.line2(), a.city(), a.state(), a.postalCode(),
                        a.country(), a.isDefault()))
                .toList();
    }
}
