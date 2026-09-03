package com.nexerp.hr.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record PositionRequest(
        @NotBlank @Size(max = 150) String title,
        UUID departmentId,
        @Size(max = 500) String description
) {
}
