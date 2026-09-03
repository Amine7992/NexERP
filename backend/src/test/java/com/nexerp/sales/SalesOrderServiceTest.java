package com.nexerp.sales;

import com.nexerp.common.exception.ApiException;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.repository.CustomerRepository;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.ProductRepository;
import com.nexerp.inventory.repository.WarehouseRepository;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.sales.domain.SalesOrder;
import com.nexerp.sales.domain.SalesOrderStatus;
import com.nexerp.sales.service.SalesOrderService;
import com.nexerp.sales.web.SalesOrderItemRequest;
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
 * Exercises the sales order lifecycle's interaction with real stock, not
 * just status transitions: confirming reserves stock, shipping converts
 * that reservation into an actual decrease, and cancelling a reserved
 * order gives the stock back.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SalesOrderServiceTest {

    @Autowired
    private SalesOrderService salesOrderService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private CustomerRepository customerRepository;

    private UUID productId;
    private UUID warehouseId;
    private UUID customerId;

    @BeforeEach
    void seed() {
        Product product = productRepository.save(new Product(
                "SKU-" + UUID.randomUUID(), "Test Widget", null, null, "unit",
                BigDecimal.TEN, BigDecimal.valueOf(19.99), 5));
        productId = product.getId();

        Warehouse warehouse = warehouseRepository.save(
                new Warehouse("Main Warehouse", "WH-" + UUID.randomUUID().toString().substring(0, 8), null));
        warehouseId = warehouse.getId();

        Customer customer = customerRepository.save(new Customer("Acme Corp", "acme@example.com", null));
        customerId = customer.getId();

        inventoryService.stockIn(productId, warehouseId, BigDecimal.valueOf(100), "initial receipt");
    }

    private SalesOrder createDraftOrder(BigDecimal quantity) {
        return salesOrderService.create(customerId, warehouseId, "test order",
                List.of(new SalesOrderItemRequest(productId, quantity, BigDecimal.valueOf(19.99))));
    }

    @Test
    void create_computesSubtotalFromLineItems() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(3));

        assertThat(order.getSubtotal()).isEqualByComparingTo("59.97");
        assertThat(order.getStatus()).isEqualTo(SalesOrderStatus.DRAFT);
        assertThat(order.getOrderNumber()).startsWith("SO-");
    }

    @Test
    void confirm_reservesStockForEachItem() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(10));

        salesOrderService.confirm(order.getId());

        var stock = inventoryService.listStock(productId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityReserved()).isEqualByComparingTo("10");
        assertThat(stock.getAvailable()).isEqualByComparingTo("90");
    }

    @Test
    void confirm_beyondAvailableStock_isRejected() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(200));

        assertThatThrownBy(() -> salesOrderService.confirm(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Insufficient available stock");
    }

    @Test
    void ship_convertsReservationIntoStockDecrease() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(10));
        salesOrderService.confirm(order.getId());

        salesOrderService.ship(order.getId());

        var stock = inventoryService.listStock(productId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityOnHand()).isEqualByComparingTo("90");
        assertThat(stock.getQuantityReserved()).isEqualByComparingTo("0");
    }

    @Test
    void cancel_afterConfirm_releasesReservedStock() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(10));
        salesOrderService.confirm(order.getId());

        salesOrderService.cancel(order.getId());

        var stock = inventoryService.listStock(productId, warehouseId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getQuantityReserved()).isEqualByComparingTo("0");
        assertThat(stock.getAvailable()).isEqualByComparingTo("100");
        assertThat(order.getStatus()).isEqualTo(SalesOrderStatus.CANCELLED);
    }

    @Test
    void cancel_afterShipment_isRejected() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(10));
        salesOrderService.confirm(order.getId());
        salesOrderService.ship(order.getId());

        assertThatThrownBy(() -> salesOrderService.cancel(order.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be cancelled");
    }

    @Test
    void update_whileNotDraft_isRejected() {
        SalesOrder order = createDraftOrder(BigDecimal.valueOf(10));
        salesOrderService.confirm(order.getId());

        assertThatThrownBy(() -> salesOrderService.update(order.getId(), warehouseId, "changed",
                List.of(new SalesOrderItemRequest(productId, BigDecimal.ONE, BigDecimal.TEN))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be DRAFT");
    }
}
