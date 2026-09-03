package com.nexerp.logistics.web;

import com.nexerp.logistics.domain.ShipmentItem;

import java.math.BigDecimal;
import java.util.UUID;

public record ShipmentItemResponse(UUID id, UUID productId, String productSku, String productName, BigDecimal quantity) {
    public static ShipmentItemResponse from(ShipmentItem item) {
        return new ShipmentItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getQuantity()
        );
    }
}
