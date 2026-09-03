package com.nexerp.inventory.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWarehouseRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 20) String code,
        @Size(max = 500) String address
) {
}
