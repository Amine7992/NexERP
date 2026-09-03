package com.nexerp.logistics.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateShipmentRequest(
        @NotNull UUID salesOrderId,
        @NotBlank @Size(max = 150) String carrier,
        @Size(max = 100) String trackingNumber,
        @Size(max = 500) String notes
) {
}
