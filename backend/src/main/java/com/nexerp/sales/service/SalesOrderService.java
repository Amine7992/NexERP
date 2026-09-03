package com.nexerp.sales.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.service.CustomerService;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.inventory.service.ProductService;
import com.nexerp.inventory.service.WarehouseService;
import com.nexerp.sales.domain.SalesOrder;
import com.nexerp.sales.domain.SalesOrderItem;
import com.nexerp.sales.domain.SalesOrderStatus;
import com.nexerp.sales.repository.SalesOrderRepository;
import com.nexerp.sales.web.SalesOrderItemRequest;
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
 * Owns the sales order lifecycle. Confirming an order reserves stock for
 * each line at the order's warehouse; shipping converts that reservation
 * into an actual stock decrease; cancelling before shipment releases
 * whatever was reserved. InventoryService remains the only code path that
 * ever touches stock quantities - this service only decides when to call it.
 */
@Service
@Transactional
public class SalesOrderService {

    private static final Set<SalesOrderStatus> CANCELLABLE =
            EnumSet.of(SalesOrderStatus.DRAFT, SalesOrderStatus.CONFIRMED, SalesOrderStatus.PROCESSING);
    private static final Set<SalesOrderStatus> RESERVED =
            EnumSet.of(SalesOrderStatus.CONFIRMED, SalesOrderStatus.PROCESSING);
    private static final Set<SalesOrderStatus> SHIPPABLE_FROM =
            EnumSet.of(SalesOrderStatus.CONFIRMED, SalesOrderStatus.PROCESSING);

    private final SalesOrderRepository salesOrderRepository;
    private final CustomerService customerService;
    private final WarehouseService warehouseService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public SalesOrderService(SalesOrderRepository salesOrderRepository, CustomerService customerService,
                              WarehouseService warehouseService, ProductService productService,
                              InventoryService inventoryService, AuditService auditService,
                              OrderNumberGenerator orderNumberGenerator) {
        this.salesOrderRepository = salesOrderRepository;
        this.customerService = customerService;
        this.warehouseService = warehouseService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<SalesOrder> list(String search, SalesOrderStatus status, UUID customerId, Pageable pageable) {
        Specification<SalesOrder> spec = Specification.allOf(
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                customerId == null ? null : (root, query, cb) -> cb.equal(root.get("customer").get("id"), customerId),
                (search == null || search.isBlank()) ? null : (root, query, cb) ->
                        cb.like(cb.lower(root.get("orderNumber")), "%" + search.toLowerCase() + "%")
        );
        Page<SalesOrder> page = salesOrderRepository.findAll(spec, pageable);
        salesOrderRepository.findAllWithDetailsByIdIn(page.getContent().stream().map(SalesOrder::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public SalesOrder get(UUID id) {
        return salesOrderRepository.findByIdWithDetails(id)
                .orElseThrow(() -> ApiException.notFound("Sales order not found"));
    }

    public SalesOrder create(UUID customerId, UUID warehouseId, String notes, List<SalesOrderItemRequest> items) {
        Customer customer = customerService.get(customerId);
        Warehouse warehouse = warehouseService.get(warehouseId);
        String orderNumber = orderNumberGenerator.generate("SO", salesOrderRepository::countByOrderNumberStartingWith);

        SalesOrder order = new SalesOrder(orderNumber, customer, warehouse, notes);
        order.replaceItems(toItemEntities(order, items));
        SalesOrder saved = salesOrderRepository.save(order);
        audit(saved.getId(), AuditAction.SALES_ORDER_CREATED);
        return saved;
    }

    public SalesOrder update(UUID id, UUID warehouseId, String notes, List<SalesOrderItemRequest> items) {
        SalesOrder order = get(id);
        requireStatus(order, SalesOrderStatus.DRAFT, "updated");
        order.setWarehouse(warehouseService.get(warehouseId));
        order.setNotes(notes);
        order.replaceItems(toItemEntities(order, items));
        audit(id, AuditAction.SALES_ORDER_UPDATED);
        return order;
    }

    public SalesOrder confirm(UUID id) {
        SalesOrder order = get(id);
        requireStatus(order, SalesOrderStatus.DRAFT, "confirmed");
        for (SalesOrderItem item : order.getItems()) {
            inventoryService.reserve(item.getProduct().getId(), order.getWarehouse().getId(), item.getQuantity(),
                    "Sales order " + order.getOrderNumber());
        }
        order.setStatus(SalesOrderStatus.CONFIRMED);
        audit(id, AuditAction.SALES_ORDER_CONFIRMED);
        return order;
    }

    public SalesOrder process(UUID id) {
        SalesOrder order = get(id);
        requireStatus(order, SalesOrderStatus.CONFIRMED, "moved to processing");
        order.setStatus(SalesOrderStatus.PROCESSING);
        audit(id, AuditAction.SALES_ORDER_UPDATED);
        return order;
    }

    public SalesOrder ship(UUID id) {
        SalesOrder order = get(id);
        if (!SHIPPABLE_FROM.contains(order.getStatus())) {
            throw ApiException.conflict("Sales order must be confirmed or processing to be shipped (currently "
                    + order.getStatus() + ")");
        }
        for (SalesOrderItem item : order.getItems()) {
            UUID productId = item.getProduct().getId();
            UUID warehouseId = order.getWarehouse().getId();
            inventoryService.releaseReservation(productId, warehouseId, item.getQuantity(),
                    "Sales order " + order.getOrderNumber() + " shipped");
            inventoryService.stockOut(productId, warehouseId, item.getQuantity(),
                    "Sales order " + order.getOrderNumber() + " shipped");
        }
        order.setStatus(SalesOrderStatus.SHIPPED);
        audit(id, AuditAction.SALES_ORDER_SHIPPED);
        return order;
    }

    public SalesOrder deliver(UUID id) {
        SalesOrder order = get(id);
        requireStatus(order, SalesOrderStatus.SHIPPED, "marked delivered");
        order.setStatus(SalesOrderStatus.DELIVERED);
        audit(id, AuditAction.SALES_ORDER_UPDATED);
        return order;
    }

    public SalesOrder complete(UUID id) {
        SalesOrder order = get(id);
        requireStatus(order, SalesOrderStatus.DELIVERED, "completed");
        order.setStatus(SalesOrderStatus.COMPLETED);
        audit(id, AuditAction.SALES_ORDER_UPDATED);
        return order;
    }

    public SalesOrder cancel(UUID id) {
        SalesOrder order = get(id);
        if (!CANCELLABLE.contains(order.getStatus())) {
            throw ApiException.conflict("Sales order cannot be cancelled once it is " + order.getStatus());
        }
        if (RESERVED.contains(order.getStatus())) {
            for (SalesOrderItem item : order.getItems()) {
                inventoryService.releaseReservation(item.getProduct().getId(), order.getWarehouse().getId(),
                        item.getQuantity(), "Sales order " + order.getOrderNumber() + " cancelled");
            }
        }
        order.setStatus(SalesOrderStatus.CANCELLED);
        audit(id, AuditAction.SALES_ORDER_CANCELLED);
        return order;
    }

    private List<SalesOrderItem> toItemEntities(SalesOrder order, List<SalesOrderItemRequest> items) {
        return items.stream()
                .map(i -> new SalesOrderItem(order, productService.get(i.productId()), i.quantity(), i.unitPrice()))
                .toList();
    }

    private void requireStatus(SalesOrder order, SalesOrderStatus expected, String actionDescription) {
        if (order.getStatus() != expected) {
            throw ApiException.conflict("Sales order must be " + expected + " to be " + actionDescription
                    + " (currently " + order.getStatus() + ")");
        }
    }

    private void audit(UUID orderId, AuditAction action) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), action, "SalesOrder", orderId.toString(), null);
    }
}
