package com.nexerp.inventory.web;

import com.nexerp.inventory.domain.InventoryMovement;
import com.nexerp.inventory.domain.MovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InventoryMovementResponse(
        UUID id,
        UUID productId,
        UUID warehouseId,
        MovementType movementType,
        BigDecimal quantity,
        UUID transferGroupId,
        String reason,
        UUID performedBy,
        Instant createdAt
) {
    public static InventoryMovementResponse from(InventoryMovement movement) {
        return new InventoryMovementResponse(movement.getId(), movement.getProductId(), movement.getWarehouseId(),
                movement.getMovementType(), movement.getQuantity(), movement.getTransferGroupId(),
                movement.getReason(), movement.getPerformedBy(), movement.getCreatedAt());
    }
}
