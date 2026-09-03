package com.nexerp.suppliers.web;

import com.nexerp.suppliers.domain.SupplierStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateSupplierRequest(
        @NotBlank @Size(max = 200) String name,
        @Email @Size(max = 255) String email,
        @Size(max = 50) String phone,
        @NotNull SupplierStatus status,
        @NotNull @Valid List<SupplierAddressRequest> addresses
) {
}
