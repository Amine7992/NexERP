package com.nexerp.production.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductionOrderItemRequest(
        @NotNull UUID componentId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal quantityRequired
) {
}
