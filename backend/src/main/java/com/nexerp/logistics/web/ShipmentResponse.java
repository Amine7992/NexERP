package com.nexerp.logistics.web;

import com.nexerp.logistics.domain.Shipment;
import com.nexerp.logistics.domain.ShipmentStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ShipmentResponse(
        UUID id,
        String shipmentNumber,
        UUID salesOrderId,
        String salesOrderNumber,
        String carrier,
        String trackingNumber,
        ShipmentStatus status,
        Instant shippedAt,
        Instant deliveredAt,
        String notes,
        List<ShipmentItemResponse> items,
        Instant createdAt
) {
    public static ShipmentResponse from(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getId(),
                shipment.getShipmentNumber(),
                shipment.getSalesOrder().getId(),
                shipment.getSalesOrder().getOrderNumber(),
                shipment.getCarrier(),
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                shipment.getShippedAt(),
                shipment.getDeliveredAt(),
                shipment.getNotes(),
                shipment.getItems().stream().map(ShipmentItemResponse::from).toList(),
                shipment.getCreatedAt()
        );
    }
}
