package com.nexerp.suppliers.web;

import com.nexerp.suppliers.domain.SupplierAddress;

import java.util.UUID;

public record SupplierAddressResponse(
        UUID id,
        String line1,
        String line2,
        String city,
        String state,
        String postalCode,
        String country,
        boolean isDefault
) {
    public static SupplierAddressResponse from(SupplierAddress address) {
        return new SupplierAddressResponse(address.getId(), address.getLine1(), address.getLine2(),
                address.getCity(), address.getState(), address.getPostalCode(), address.getCountry(),
                address.isDefault());
    }
}
