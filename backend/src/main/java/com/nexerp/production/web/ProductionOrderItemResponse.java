package com.nexerp.production.web;

import com.nexerp.production.domain.ProductionOrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductionOrderItemResponse(
        UUID id,
        UUID componentId,
        String componentSku,
        String componentName,
        BigDecimal quantityRequired
) {
    public static ProductionOrderItemResponse from(ProductionOrderItem item) {
        return new ProductionOrderItemResponse(
                item.getId(),
                item.getComponent().getId(),
                item.getComponent().getSku(),
                item.getComponent().getName(),
                item.getQuantityRequired()
        );
    }
}
