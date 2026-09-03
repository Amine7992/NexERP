package com.nexerp.purchases.web;

import com.nexerp.purchases.domain.PurchaseOrder;
import com.nexerp.purchases.domain.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
        UUID id,
        String orderNumber,
        UUID supplierId,
        String supplierName,
        UUID warehouseId,
        String warehouseName,
        PurchaseOrderStatus status,
        Instant orderDate,
        String notes,
        BigDecimal subtotal,
        List<PurchaseOrderItemResponse> items,
        Instant createdAt
) {
    public static PurchaseOrderResponse from(PurchaseOrder order) {
        return new PurchaseOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getSupplier().getId(),
                order.getSupplier().getName(),
                order.getWarehouse().getId(),
                order.getWarehouse().getName(),
                order.getStatus(),
                order.getOrderDate(),
                order.getNotes(),
                order.getSubtotal(),
                order.getItems().stream().map(PurchaseOrderItemResponse::from).toList(),
                order.getCreatedAt()
        );
    }
}
