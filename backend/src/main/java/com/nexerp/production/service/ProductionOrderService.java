package com.nexerp.production.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.inventory.service.ProductService;
import com.nexerp.inventory.service.WarehouseService;
import com.nexerp.production.domain.ProductionOrder;
import com.nexerp.production.domain.ProductionOrderItem;
import com.nexerp.production.domain.ProductionOrderStatus;
import com.nexerp.production.repository.ProductionOrderRepository;
import com.nexerp.production.web.ProductionOrderItemRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Owns the production order lifecycle: DRAFT -> PLANNED -> IN_PROGRESS ->
 * COMPLETED, or CANCELLED (before IN_PROGRESS). Planning reserves every
 * component at the order's warehouse (mirrors SalesOrder.confirm);
 * starting releases that reservation and consumes the components for real
 * (mirrors SalesOrder.ship); completing stocks in the finished product.
 * InventoryService remains the only code path that ever touches stock
 * quantities - this service only decides when to call it.
 */
@Service
@Transactional
public class ProductionOrderService {

    private final ProductionOrderRepository productionOrderRepository;
    private final ProductService productService;
    private final WarehouseService warehouseService;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public ProductionOrderService(ProductionOrderRepository productionOrderRepository, ProductService productService,
                                   WarehouseService warehouseService, InventoryService inventoryService,
                                   AuditService auditService, OrderNumberGenerator orderNumberGenerator) {
        this.productionOrderRepository = productionOrderRepository;
        this.productService = productService;
        this.warehouseService = warehouseService;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<ProductionOrder> list(String search, ProductionOrderStatus status, UUID productId, Pageable pageable) {
        Specification<ProductionOrder> spec = Specification.allOf(
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                productId == null ? null : (root, query, cb) -> cb.equal(root.get("product").get("id"), productId),
                (search == null || search.isBlank()) ? null : (root, query, cb) ->
                        cb.like(cb.lower(root.get("orderNumber")), "%" + search.toLowerCase() + "%")
        );
        Page<ProductionOrder> page = productionOrderRepository.findAll(spec, pageable);
        productionOrderRepository.findAllWithDetailsByIdIn(page.getContent().stream().map(ProductionOrder::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public ProductionOrder get(UUID id) {
        return productionOrderRepository.findByIdWithDetails(id)
                .orElseThrow(() -> ApiException.notFound("Production order not found"));
    }

    public ProductionOrder create(UUID productId, UUID warehouseId, BigDecimal quantity, LocalDate startDate,
                                   String notes, List<ProductionOrderItemRequest> items) {
        Product product = productService.get(productId);
        Warehouse warehouse = warehouseService.get(warehouseId);
        String orderNumber = orderNumberGenerator.generate("MO", productionOrderRepository::countByOrderNumberStartingWith);

        ProductionOrder order = new ProductionOrder(orderNumber, product, warehouse, quantity, startDate, notes);
        order.replaceItems(toItemEntities(order, items));
        ProductionOrder saved = productionOrderRepository.save(order);
        audit(saved.getId(), AuditAction.PRODUCTION_ORDER_CREATED);
        return saved;
    }

    public ProductionOrder update(UUID id, UUID warehouseId, BigDecimal quantity, LocalDate startDate, String notes,
                                   List<ProductionOrderItemRequest> items) {
        ProductionOrder order = get(id);
        requireStatus(order, ProductionOrderStatus.DRAFT, "updated");
        order.setWarehouse(warehouseService.get(warehouseId));
        order.setQuantity(quantity);
        order.setStartDate(startDate);
        order.setNotes(notes);
        order.replaceItems(toItemEntities(order, items));
        audit(id, AuditAction.PRODUCTION_ORDER_UPDATED);
        return order;
    }

    public ProductionOrder plan(UUID id) {
        ProductionOrder order = get(id);
        requireStatus(order, ProductionOrderStatus.DRAFT, "planned");
        for (ProductionOrderItem item : order.getItems()) {
            inventoryService.reserve(item.getComponent().getId(), order.getWarehouse().getId(),
                    item.getQuantityRequired(), "Production order " + order.getOrderNumber());
        }
        order.setStatus(ProductionOrderStatus.PLANNED);
        audit(id, AuditAction.PRODUCTION_ORDER_PLANNED);
        return order;
    }

    public ProductionOrder start(UUID id) {
        ProductionOrder order = get(id);
        requireStatus(order, ProductionOrderStatus.PLANNED, "started");
        for (ProductionOrderItem item : order.getItems()) {
            UUID componentId = item.getComponent().getId();
            UUID warehouseId = order.getWarehouse().getId();
            inventoryService.releaseReservation(componentId, warehouseId, item.getQuantityRequired(),
                    "Production order " + order.getOrderNumber() + " started");
            inventoryService.stockOut(componentId, warehouseId, item.getQuantityRequired(),
                    "Production order " + order.getOrderNumber() + " started");
        }
        order.setStatus(ProductionOrderStatus.IN_PROGRESS);
        audit(id, AuditAction.PRODUCTION_ORDER_STARTED);
        return order;
    }

    public ProductionOrder complete(UUID id) {
        ProductionOrder order = get(id);
        requireStatus(order, ProductionOrderStatus.IN_PROGRESS, "completed");
        inventoryService.stockIn(order.getProduct().getId(), order.getWarehouse().getId(), order.getQuantity(),
                "Production order " + order.getOrderNumber() + " completed");
        order.setStatus(ProductionOrderStatus.COMPLETED);
        order.setEndDate(LocalDate.now());
        audit(id, AuditAction.PRODUCTION_ORDER_COMPLETED);
        return order;
    }

    public ProductionOrder cancel(UUID id) {
        ProductionOrder order = get(id);
        if (order.getStatus() != ProductionOrderStatus.DRAFT && order.getStatus() != ProductionOrderStatus.PLANNED) {
            throw ApiException.conflict("Production order cannot be cancelled once it is " + order.getStatus());
        }
        if (order.getStatus() == ProductionOrderStatus.PLANNED) {
            for (ProductionOrderItem item : order.getItems()) {
                inventoryService.releaseReservation(item.getComponent().getId(), order.getWarehouse().getId(),
                        item.getQuantityRequired(), "Production order " + order.getOrderNumber() + " cancelled");
            }
        }
        order.setStatus(ProductionOrderStatus.CANCELLED);
        audit(id, AuditAction.PRODUCTION_ORDER_CANCELLED);
        return order;
    }

    private List<ProductionOrderItem> toItemEntities(ProductionOrder order, List<ProductionOrderItemRequest> items) {
        return items.stream()
                .map(i -> new ProductionOrderItem(order, productService.get(i.componentId()), i.quantityRequired()))
                .toList();
    }

    private void requireStatus(ProductionOrder order, ProductionOrderStatus expected, String actionDescription) {
        if (order.getStatus() != expected) {
            throw ApiException.conflict("Production order must be " + expected + " to be " + actionDescription
                    + " (currently " + order.getStatus() + ")");
        }
    }

    private void audit(UUID orderId, AuditAction action) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), action, "ProductionOrder", orderId.toString(), null);
    }
}
