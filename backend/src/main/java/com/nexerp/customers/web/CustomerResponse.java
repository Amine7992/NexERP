package com.nexerp.customers.web;

import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.domain.CustomerStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String name,
        String email,
        String phone,
        CustomerStatus status,
        List<AddressResponse> addresses,
        Instant createdAt
) {
    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getStatus(),
                customer.getAddresses().stream().map(AddressResponse::from).toList(),
                customer.getCreatedAt()
        );
    }
}
