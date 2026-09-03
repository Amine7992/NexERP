package com.nexerp.purchases.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.inventory.service.ProductService;
import com.nexerp.inventory.service.WarehouseService;
import com.nexerp.purchases.domain.PurchaseOrder;
import com.nexerp.purchases.domain.PurchaseOrderItem;
import com.nexerp.purchases.domain.PurchaseOrderStatus;
import com.nexerp.purchases.repository.PurchaseOrderRepository;
import com.nexerp.purchases.web.PurchaseOrderItemRequest;
import com.nexerp.suppliers.domain.Supplier;
import com.nexerp.suppliers.service.SupplierService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Owns the purchase order lifecycle. Unlike sales orders, there is no
 * reservation step - stock only moves once goods are actually received,
 * at which point every line is stocked in at the order's warehouse.
 */
@Service
@Transactional
public class PurchaseOrderService {

    private static final Set<PurchaseOrderStatus> CANCELLABLE = EnumSet.of(
            PurchaseOrderStatus.DRAFT, PurchaseOrderStatus.SUBMITTED, PurchaseOrderStatus.APPROVED,
            PurchaseOrderStatus.ORDERED);

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierService supplierService;
    private final WarehouseService warehouseService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository, SupplierService supplierService,
                                 WarehouseService warehouseService, ProductService productService,
                                 InventoryService inventoryService, AuditService auditService,
                                 OrderNumberGenerator orderNumberGenerator) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierService = supplierService;
        this.warehouseService = warehouseService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrder> list(String search, PurchaseOrderStatus status, UUID supplierId, Pageable pageable) {
        Specification<PurchaseOrder> spec = Specification.allOf(
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                supplierId == null ? null : (root, query, cb) -> cb.equal(root.get("supplier").get("id"), supplierId),
                (search == null || search.isBlank()) ? null : (root, query, cb) ->
                        cb.like(cb.lower(root.get("orderNumber")), "%" + search.toLowerCase() + "%")
        );
        Page<PurchaseOrder> page = purchaseOrderRepository.findAll(spec, pageable);
        purchaseOrderRepository.findAllWithDetailsByIdIn(page.getContent().stream().map(PurchaseOrder::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public PurchaseOrder get(UUID id) {
        return purchaseOrderRepository.findByIdWithDetails(id)
                .orElseThrow(() -> ApiException.notFound("Purchase order not found"));
    }

    public PurchaseOrder create(UUID supplierId, UUID warehouseId, String notes, List<PurchaseOrderItemRequest> items) {
        Supplier supplier = supplierService.get(supplierId);
        Warehouse warehouse = warehouseService.get(warehouseId);
        String orderNumber = orderNumberGenerator.generate("PO", purchaseOrderRepository::countByOrderNumberStartingWith);

        PurchaseOrder order = new PurchaseOrder(orderNumber, supplier, warehouse, notes);
        order.replaceItems(toItemEntities(order, items));
        PurchaseOrder saved = purchaseOrderRepository.save(order);
        audit(saved.getId(), AuditAction.PURCHASE_ORDER_CREATED);
        return saved;
    }

    public PurchaseOrder update(UUID id, UUID warehouseId, String notes, List<PurchaseOrderItemRequest> items) {
        PurchaseOrder order = get(id);
        requireStatus(order, PurchaseOrderStatus.DRAFT, "updated");
        order.setWarehouse(warehouseService.get(warehouseId));
        order.setNotes(notes);
        order.replaceItems(toItemEntities(order, items));
        audit(id, AuditAction.PURCHASE_ORDER_UPDATED);
        return order;
    }

    public PurchaseOrder submit(UUID id) {
        PurchaseOrder order = get(id);
        requireStatus(order, PurchaseOrderStatus.DRAFT, "submitted");
        order.setStatus(PurchaseOrderStatus.SUBMITTED);
        audit(id, AuditAction.PURCHASE_ORDER_UPDATED);
        return order;
    }

    public PurchaseOrder approve(UUID id) {
        PurchaseOrder order = get(id);
        requireStatus(order, PurchaseOrderStatus.SUBMITTED, "approved");
        order.setStatus(PurchaseOrderStatus.APPROVED);
        audit(id, AuditAction.PURCHASE_ORDER_APPROVED);
        return order;
    }

    public PurchaseOrder markOrdered(UUID id) {
        PurchaseOrder order = get(id);
        requireStatus(order, PurchaseOrderStatus.APPROVED, "marked as ordered");
        order.setStatus(PurchaseOrderStatus.ORDERED);
        audit(id, AuditAction.PURCHASE_ORDER_UPDATED);
        return order;
    }

    public PurchaseOrder receive(UUID id) {
        PurchaseOrder order = get(id);
        requireStatus(order, PurchaseOrderStatus.ORDERED, "received");
        for (PurchaseOrderItem item : order.getItems()) {
            inventoryService.stockIn(item.getProduct().getId(), order.getWarehouse().getId(), item.getQuantity(),
                    "Purchase order " + order.getOrderNumber() + " received");
        }
        order.setStatus(PurchaseOrderStatus.RECEIVED);
        audit(id, AuditAction.PURCHASE_ORDER_RECEIVED);
        return order;
    }

    public PurchaseOrder complete(UUID id) {
        PurchaseOrder order = get(id);
        requireStatus(order, PurchaseOrderStatus.RECEIVED, "completed");
        order.setStatus(PurchaseOrderStatus.COMPLETED);
        audit(id, AuditAction.PURCHASE_ORDER_UPDATED);
        return order;
    }

    public PurchaseOrder cancel(UUID id) {
        PurchaseOrder order = get(id);
        if (!CANCELLABLE.contains(order.getStatus())) {
            throw ApiException.conflict("Purchase order cannot be cancelled once it is " + order.getStatus());
        }
        order.setStatus(PurchaseOrderStatus.CANCELLED);
        audit(id, AuditAction.PURCHASE_ORDER_CANCELLED);
        return order;
    }

    private List<PurchaseOrderItem> toItemEntities(PurchaseOrder order, List<PurchaseOrderItemRequest> items) {
        return items.stream()
                .map(i -> new PurchaseOrderItem(order, productService.get(i.productId()), i.quantity(), i.unitCost()))
                .toList();
    }

    private void requireStatus(PurchaseOrder order, PurchaseOrderStatus expected, String actionDescription) {
        if (order.getStatus() != expected) {
            throw ApiException.conflict("Purchase order must be " + expected + " to be " + actionDescription
                    + " (currently " + order.getStatus() + ")");
        }
    }

    private void audit(UUID orderId, AuditAction action) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), action, "PurchaseOrder", orderId.toString(), null);
    }
}
