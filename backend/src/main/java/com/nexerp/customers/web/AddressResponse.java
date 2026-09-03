package com.nexerp.customers.web;

import com.nexerp.customers.domain.CustomerAddress;

import java.util.UUID;

public record AddressResponse(
        UUID id,
        String line1,
        String line2,
        String city,
        String state,
        String postalCode,
        String country,
        boolean isDefault
) {
    public static AddressResponse from(CustomerAddress address) {
        return new AddressResponse(address.getId(), address.getLine1(), address.getLine2(), address.getCity(),
                address.getState(), address.getPostalCode(), address.getCountry(), address.isDefault());
    }
}
