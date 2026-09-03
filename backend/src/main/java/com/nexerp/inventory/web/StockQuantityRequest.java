package com.nexerp.inventory.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/** Shared shape for stock-in, stock-out, reserve and release-reservation. */
public record StockQuantityRequest(
        @NotNull UUID productId,
        @NotNull UUID warehouseId,
        @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal quantity,
        @Size(max = 255) String reason
) {
}
