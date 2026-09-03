package com.nexerp.purchases;

import com.nexerp.common.exception.ApiException;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.ProductRepository;
import com.nexerp.inventory.repository.WarehouseRepository;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.purchases.domain.PurchaseOrder;
import com.nexerp.purchases.domain.PurchaseOrderStatus;
import com.nexerp.purchases.service.PurchaseOrderService;
import com.nexerp.purchases.web.PurchaseOrderItemRequest;
import com.nexerp.suppliers.domain.Supplier;
import com.nexerp.suppliers.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the purchase order lifecycle's interaction with real stock:
 * receiving stocks every line in at the order's warehouse, and only a
 * RECEIVED order has done so.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PurchaseOrderServiceTest {

    @Autowired
    private PurchaseOrderService purchaseOrderService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private SupplierRepository supplierRepository;

    private UUID productId;
    private UUID warehouseId;
    private UUID supplierId;

    @BeforeEach
    void seed() {
        Product product = productRepository.save(new Product(
                "SKU-" + UUID.randomUUID(), "Test Widget", null, null, "unit",
                BigDecimal.TEN, BigDecimal.valueOf(19.99), 5));
        productId = product.getId();

        Warehouse warehouse = warehouseRepository.save(
                new Warehouse("Main Warehouse", "WH-" + UUID.randomUUID().toString().substring(0, 8), null));
        warehouseId = warehouse.getId();

        Supplier supplier = supplierRepository.save(new Supplier("Acme Supply", "supply@example.com", null));
        supplierId = supplier.getId();
    }

    private PurchaseOrder createDraftOrder(BigDecimal quantity) {
        return purchaseOrderService.create(supplierId, warehouseId, "test order",
                List.of(new PurchaseOrderItemRequest(productId, quantity, BigDecimal.TEN)));
    }

    private PurchaseOrder advanceToOrdered(PurchaseOrder order) {
        purchaseOrderService.submit(order.getId());
        purchaseOrderService.approve(order.getId());
        return purchaseOrderService.markOrdered(order.getId());
    }

    @Test
    void create_computesSubtotalFromLineItems() {
        PurchaseOrder order = createDraftOrder(BigDecimal.valueOf(5));

        assertThat(order.getSubtotal()).isEqualByComparingTo("50.00");
        assertThat(order.getOrderNumber()).startsWith("PO-");
    }

    @Test
    void receive_beforeOrdered_isRejected() {
        PurchaseOrder order = createDraftOrder(BigDecimal.valueOf(5));

        assertThatThrownBy(() -> purchaseOrderService.receive(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be ORDERED");
    }

    @Test
    void receive_stocksInEveryLineAtTheOrderWarehouse() {
        PurchaseOrder order = createDraftOrder(BigDecimal.valueOf(25));
        advanceToOrdered(order);

        purchaseOrderService.receive(order.getId());

        var stock = inventoryService.listStock(productId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityOnHand()).isEqualByComparingTo("25");
    }

    @Test
    void fullLifecycle_reachesCompleted() {
        PurchaseOrder order = createDraftOrder(BigDecimal.valueOf(5));
        advanceToOrdered(order);
        purchaseOrderService.receive(order.getId());

        PurchaseOrder completed = purchaseOrderService.complete(order.getId());

        assertThat(completed.getStatus()).isEqualTo(PurchaseOrderStatus.COMPLETED);
    }

    @Test
    void cancel_afterReceived_isRejected() {
        PurchaseOrder order = createDraftOrder(BigDecimal.valueOf(5));
        advanceToOrdered(order);
        purchaseOrderService.receive(order.getId());

        assertThatThrownBy(() -> purchaseOrderService.cancel(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be cancelled");
    }

    @Test
    void approve_withoutPermissionPathButWrongStatus_isRejected() {
        PurchaseOrder order = createDraftOrder(BigDecimal.valueOf(5));

        assertThatThrownBy(() -> purchaseOrderService.approve(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be SUBMITTED");
    }
}
