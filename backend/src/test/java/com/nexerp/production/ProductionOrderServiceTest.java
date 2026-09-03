package com.nexerp.production;

import com.nexerp.common.exception.ApiException;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.ProductRepository;
import com.nexerp.inventory.repository.WarehouseRepository;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.production.domain.ProductionOrder;
import com.nexerp.production.domain.ProductionOrderStatus;
import com.nexerp.production.service.ProductionOrderService;
import com.nexerp.production.web.ProductionOrderItemRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the production order lifecycle's interaction with real stock:
 * planning reserves components, starting consumes them for real, and only
 * completing stocks in the finished product - mirroring
 * SalesOrderServiceTest's coverage of the same reserve/consume shape.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProductionOrderServiceTest {

    @Autowired
    private ProductionOrderService productionOrderService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;

    private UUID finishedProductId;
    private UUID componentId;
    private UUID warehouseId;

    @BeforeEach
    void seed() {
        Product finished = productRepository.save(new Product(
                "SKU-FIN-" + UUID.randomUUID(), "Assembled Widget", null, null, "unit",
                BigDecimal.TEN, BigDecimal.valueOf(49.99), 0));
        finishedProductId = finished.getId();

        Product component = productRepository.save(new Product(
                "SKU-COMP-" + UUID.randomUUID(), "Widget Bracket", null, null, "unit",
                BigDecimal.ONE, BigDecimal.valueOf(2.5), 0));
        componentId = component.getId();

        Warehouse warehouse = warehouseRepository.save(
                new Warehouse("Factory", "WH-" + UUID.randomUUID().toString().substring(0, 8), null));
        warehouseId = warehouse.getId();

        inventoryService.stockIn(componentId, warehouseId, BigDecimal.valueOf(100), "initial receipt");
    }

    private ProductionOrder createDraftOrder(BigDecimal finishedQuantity, BigDecimal componentQuantity) {
        return productionOrderService.create(finishedProductId, warehouseId, finishedQuantity, LocalDate.now(),
                "test run", List.of(new ProductionOrderItemRequest(componentId, componentQuantity)));
    }

    @Test
    void create_generatesOrderNumber() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));

        assertThat(order.getOrderNumber()).startsWith("MO-");
        assertThat(order.getStatus()).isEqualTo(ProductionOrderStatus.DRAFT);
    }

    @Test
    void plan_reservesComponentStock() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));

        productionOrderService.plan(order.getId());

        var stock = inventoryService.listStock(componentId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityReserved()).isEqualByComparingTo("20");
        assertThat(stock.getAvailable()).isEqualByComparingTo("80");
    }

    @Test
    void plan_beyondAvailableComponentStock_isRejected() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(200));

        assertThatThrownBy(() -> productionOrderService.plan(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Insufficient available stock");
    }

    @Test
    void start_consumesComponentsForReal() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));
        productionOrderService.plan(order.getId());

        productionOrderService.start(order.getId());

        var stock = inventoryService.listStock(componentId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityOnHand()).isEqualByComparingTo("80");
        assertThat(stock.getQuantityReserved()).isEqualByComparingTo("0");
    }

    @Test
    void complete_stocksInTheFinishedProduct() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));
        productionOrderService.plan(order.getId());
        productionOrderService.start(order.getId());

        ProductionOrder completed = productionOrderService.complete(order.getId());

        var finishedStock = inventoryService.listStock(finishedProductId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(finishedStock.getQuantityOnHand()).isEqualByComparingTo("10");
        assertThat(completed.getStatus()).isEqualTo(ProductionOrderStatus.COMPLETED);
        assertThat(completed.getEndDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void cancel_afterPlanned_releasesReservedComponents() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));
        productionOrderService.plan(order.getId());

        productionOrderService.cancel(order.getId());

        var stock = inventoryService.listStock(componentId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityReserved()).isEqualByComparingTo("0");
        assertThat(order.getStatus()).isEqualTo(ProductionOrderStatus.CANCELLED);
    }

    @Test
    void cancel_afterStarted_isRejected() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));
        productionOrderService.plan(order.getId());
        productionOrderService.start(order.getId());

        assertThatThrownBy(() -> productionOrderService.cancel(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be cancelled");
    }

    @Test
    void update_whileNotDraft_isRejected() {
        ProductionOrder order = createDraftOrder(BigDecimal.TEN, BigDecimal.valueOf(20));
        productionOrderService.plan(order.getId());

        assertThatThrownBy(() -> productionOrderService.update(order.getId(), warehouseId, BigDecimal.TEN,
                LocalDate.now(), "changed", List.of(new ProductionOrderItemRequest(componentId, BigDecimal.ONE))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be DRAFT");
    }
}
