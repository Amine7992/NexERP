package com.nexerp.inventory.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/** `delta` is signed: positive increases stock, negative decreases it. */
public record AdjustmentRequest(
        @NotNull UUID productId,
        @NotNull UUID warehouseId,
        @NotNull BigDecimal delta,
        @Size(max = 255) String reason
) {
}
