package com.nexerp.logistics.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.logistics.domain.Shipment;
import com.nexerp.logistics.domain.ShipmentItem;
import com.nexerp.logistics.domain.ShipmentStatus;
import com.nexerp.logistics.repository.ShipmentRepository;
import com.nexerp.sales.domain.SalesOrder;
import com.nexerp.sales.service.SalesOrderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Owns shipment tracking: PENDING -> IN_TRANSIT -> DELIVERED, or CANCELLED
 * before delivery. This is purely a logistics-tracking record (carrier,
 * tracking number, delivery confirmation) - it never touches stock, since
 * SalesOrder.ship() already owns that consequence. A sales order can have
 * at most one non-cancelled shipment at a time, matching its own "no split
 * shipments" constraint while still allowing a fresh shipment to be
 * created after a cancelled one.
 */
@Service
@Transactional
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final SalesOrderService salesOrderService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public ShipmentService(ShipmentRepository shipmentRepository, SalesOrderService salesOrderService,
                            AuditService auditService, OrderNumberGenerator orderNumberGenerator) {
        this.shipmentRepository = shipmentRepository;
        this.salesOrderService = salesOrderService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<Shipment> list(String search, ShipmentStatus status, UUID salesOrderId, Pageable pageable) {
        Specification<Shipment> spec = Specification.allOf(
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                salesOrderId == null ? null : (root, query, cb) -> cb.equal(root.get("salesOrder").get("id"), salesOrderId),
                (search == null || search.isBlank()) ? null : (root, query, cb) -> cb.or(
                        cb.like(cb.lower(root.get("shipmentNumber")), "%" + search.toLowerCase() + "%"),
                        cb.like(cb.lower(root.get("trackingNumber")), "%" + search.toLowerCase() + "%"))
        );
        Page<Shipment> page = shipmentRepository.findAll(spec, pageable);
        shipmentRepository.findAllWithDetailsByIdIn(page.getContent().stream().map(Shipment::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public Shipment get(UUID id) {
        return shipmentRepository.findByIdWithDetails(id).orElseThrow(() -> ApiException.notFound("Shipment not found"));
    }

    public Shipment create(UUID salesOrderId, String carrier, String trackingNumber, String notes) {
        SalesOrder salesOrder = salesOrderService.get(salesOrderId);
        if (shipmentRepository.existsBySalesOrderIdAndStatusNot(salesOrderId, ShipmentStatus.CANCELLED)) {
            throw ApiException.conflict("This sales order already has an active shipment");
        }
        String shipmentNumber = orderNumberGenerator.generate("SHP", shipmentRepository::countByShipmentNumberStartingWith);

        Shipment shipment = new Shipment(shipmentNumber, salesOrder, carrier, trackingNumber, notes);
        shipment.replaceItems(salesOrder.getItems().stream()
                .map(item -> new ShipmentItem(shipment, item.getProduct(), item.getQuantity()))
                .toList());
        Shipment saved = shipmentRepository.save(shipment);
        audit(saved.getId(), AuditAction.SHIPMENT_CREATED);
        return saved;
    }

    public Shipment dispatch(UUID id) {
        Shipment shipment = get(id);
        requireStatus(shipment, ShipmentStatus.PENDING, "dispatched");
        shipment.setShippedAt(Instant.now());
        shipment.setStatus(ShipmentStatus.IN_TRANSIT);
        audit(id, AuditAction.SHIPMENT_DISPATCHED);
        return shipment;
    }

    public Shipment deliver(UUID id) {
        Shipment shipment = get(id);
        requireStatus(shipment, ShipmentStatus.IN_TRANSIT, "marked delivered");
        shipment.setDeliveredAt(Instant.now());
        shipment.setStatus(ShipmentStatus.DELIVERED);
        audit(id, AuditAction.SHIPMENT_DELIVERED);
        return shipment;
    }

    public Shipment cancel(UUID id) {
        Shipment shipment = get(id);
        if (shipment.getStatus() != ShipmentStatus.PENDING && shipment.getStatus() != ShipmentStatus.IN_TRANSIT) {
            throw ApiException.conflict("Shipment cannot be cancelled once it is " + shipment.getStatus());
        }
        shipment.setStatus(ShipmentStatus.CANCELLED);
        audit(id, AuditAction.SHIPMENT_CANCELLED);
        return shipment;
    }

    private void requireStatus(Shipment shipment, ShipmentStatus expected, String actionDescription) {
        if (shipment.getStatus() != expected) {
            throw ApiException.conflict("Shipment must be " + expected + " to be " + actionDescription
                    + " (currently " + shipment.getStatus() + ")");
        }
    }

    private void audit(UUID shipmentId, AuditAction action) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), action, "Shipment", shipmentId.toString(), null);
    }
}
