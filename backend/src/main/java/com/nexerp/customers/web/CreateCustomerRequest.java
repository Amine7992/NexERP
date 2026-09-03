package com.nexerp.customers.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateCustomerRequest(
        @NotBlank @Size(max = 200) String name,
        @Email @Size(max = 255) String email,
        @Size(max = 50) String phone,
        @NotNull @Valid List<AddressRequest> addresses
) {
}
