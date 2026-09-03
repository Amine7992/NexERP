package com.nexerp.purchases.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreatePurchaseOrderRequest(
        @NotNull UUID supplierId,
        @NotNull UUID warehouseId,
        @Size(max = 1000) String notes,
        @NotEmpty @Valid List<PurchaseOrderItemRequest> items
) {
}
