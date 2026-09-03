package com.nexerp.sales.web;

import com.nexerp.sales.domain.SalesOrder;
import com.nexerp.sales.domain.SalesOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SalesOrderResponse(
        UUID id,
        String orderNumber,
        UUID customerId,
        String customerName,
        UUID warehouseId,
        String warehouseName,
        SalesOrderStatus status,
        Instant orderDate,
        String notes,
        BigDecimal subtotal,
        List<SalesOrderItemResponse> items,
        Instant createdAt
) {
    public static SalesOrderResponse from(SalesOrder order) {
        return new SalesOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getWarehouse().getId(),
                order.getWarehouse().getName(),
                order.getStatus(),
                order.getOrderDate(),
                order.getNotes(),
                order.getSubtotal(),
                order.getItems().stream().map(SalesOrderItemResponse::from).toList(),
                order.getCreatedAt()
        );
    }
}
