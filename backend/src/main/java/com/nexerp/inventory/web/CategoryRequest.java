package com.nexerp.inventory.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CategoryRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        UUID parentId
) {
}
