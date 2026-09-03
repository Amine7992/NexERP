package com.nexerp.production.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record UpdateProductionOrderRequest(
        @NotNull UUID warehouseId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal quantity,
        @NotNull LocalDate startDate,
        @Size(max = 1000) String notes,
        @NotEmpty @Valid List<ProductionOrderItemRequest> items
) {
}
