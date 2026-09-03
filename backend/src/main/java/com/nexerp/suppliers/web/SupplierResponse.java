package com.nexerp.suppliers.web;

import com.nexerp.suppliers.domain.Supplier;
import com.nexerp.suppliers.domain.SupplierStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SupplierResponse(
        UUID id,
        String name,
        String email,
        String phone,
        SupplierStatus status,
        List<SupplierAddressResponse> addresses,
        Instant createdAt
) {
    public static SupplierResponse from(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getStatus(),
                supplier.getAddresses().stream().map(SupplierAddressResponse::from).toList(),
                supplier.getCreatedAt()
        );
    }
}
