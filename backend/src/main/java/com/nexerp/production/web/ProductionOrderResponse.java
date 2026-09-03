package com.nexerp.production.web;

import com.nexerp.production.domain.ProductionOrder;
import com.nexerp.production.domain.ProductionOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProductionOrderResponse(
        UUID id,
        String orderNumber,
        UUID productId,
        String productSku,
        String productName,
        UUID warehouseId,
        String warehouseName,
        BigDecimal quantity,
        ProductionOrderStatus status,
        LocalDate startDate,
        LocalDate endDate,
        String notes,
        List<ProductionOrderItemResponse> items,
        Instant createdAt
) {
    public static ProductionOrderResponse from(ProductionOrder order) {
        return new ProductionOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getProduct().getId(),
                order.getProduct().getSku(),
                order.getProduct().getName(),
                order.getWarehouse().getId(),
                order.getWarehouse().getName(),
                order.getQuantity(),
                order.getStatus(),
                order.getStartDate(),
                order.getEndDate(),
                order.getNotes(),
                order.getItems().stream().map(ProductionOrderItemResponse::from).toList(),
                order.getCreatedAt()
        );
    }
}
