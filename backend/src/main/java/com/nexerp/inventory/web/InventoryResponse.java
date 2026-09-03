package com.nexerp.inventory.web;

import com.nexerp.inventory.domain.Inventory;

import java.math.BigDecimal;
import java.util.UUID;

public record InventoryResponse(
        UUID id,
        UUID productId,
        String productSku,
        String productName,
        UUID warehouseId,
        String warehouseName,
        BigDecimal quantityOnHand,
        BigDecimal quantityReserved,
        BigDecimal quantityAvailable
) {
    public static InventoryResponse from(Inventory inventory) {
        return new InventoryResponse(
                inventory.getId(),
                inventory.getProduct().getId(),
                inventory.getProduct().getSku(),
                inventory.getProduct().getName(),
                inventory.getWarehouse().getId(),
                inventory.getWarehouse().getName(),
                inventory.getQuantityOnHand(),
                inventory.getQuantityReserved(),
                inventory.getAvailable()
        );
    }
}
