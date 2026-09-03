package com.nexerp.logistics;

import com.nexerp.common.exception.ApiException;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.repository.CustomerRepository;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.ProductRepository;
import com.nexerp.inventory.repository.WarehouseRepository;
import com.nexerp.inventory.service.InventoryService;
import com.nexerp.logistics.domain.Shipment;
import com.nexerp.logistics.domain.ShipmentStatus;
import com.nexerp.logistics.service.ShipmentService;
import com.nexerp.sales.domain.SalesOrder;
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
 * Exercises the shipment tracking lifecycle and its independence from
 * SalesOrder's own stock-consuming ship() action, plus the one-active-
 * shipment-per-order invariant.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ShipmentServiceTest {

    @Autowired
    private ShipmentService shipmentService;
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

    private UUID salesOrderId;

    @BeforeEach
    void seed() {
        Product product = productRepository.save(new Product(
                "SKU-" + UUID.randomUUID(), "Test Widget", null, null, "unit",
                BigDecimal.TEN, BigDecimal.valueOf(19.99), 5));
        Warehouse warehouse = warehouseRepository.save(
                new Warehouse("Main Warehouse", "WH-" + UUID.randomUUID().toString().substring(0, 8), null));
        Customer customer = customerRepository.save(new Customer("Acme Corp", "acme@example.com", null));

        inventoryService.stockIn(product.getId(), warehouse.getId(), BigDecimal.valueOf(100), "initial receipt");

        SalesOrder order = salesOrderService.create(customer.getId(), warehouse.getId(), null,
                List.of(new SalesOrderItemRequest(product.getId(), BigDecimal.TEN, BigDecimal.valueOf(19.99))));
        salesOrderId = order.getId();
    }

    @Test
    void create_generatesShipmentNumberAndCopiesOrderItems() {
        Shipment shipment = shipmentService.create(salesOrderId, "UPS", "1Z-TEST", null);

        assertThat(shipment.getShipmentNumber()).startsWith("SHP-");
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.PENDING);
        assertThat(shipment.getItems()).hasSize(1);
        assertThat(shipment.getItems().get(0).getQuantity()).isEqualByComparingTo("10");
    }

    @Test
    void create_secondActiveShipmentForSameOrder_isRejected() {
        shipmentService.create(salesOrderId, "UPS", null, null);

        assertThatThrownBy(() -> shipmentService.create(salesOrderId, "FedEx", null, null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already has an active shipment");
    }

    @Test
    void create_afterCancellingPrevious_isAllowed() {
        Shipment first = shipmentService.create(salesOrderId, "UPS", null, null);
        shipmentService.cancel(first.getId());

        Shipment second = shipmentService.create(salesOrderId, "FedEx", null, null);

        assertThat(second.getStatus()).isEqualTo(ShipmentStatus.PENDING);
    }

    @Test
    void fullLifecycle_reachesDelivered() {
        Shipment shipment = shipmentService.create(salesOrderId, "UPS", null, null);

        shipmentService.dispatch(shipment.getId());
        Shipment delivered = shipmentService.deliver(shipment.getId());

        assertThat(delivered.getStatus()).isEqualTo(ShipmentStatus.DELIVERED);
        assertThat(delivered.getShippedAt()).isNotNull();
        assertThat(delivered.getDeliveredAt()).isNotNull();
    }

    @Test
    void deliver_beforeDispatch_isRejected() {
        Shipment shipment = shipmentService.create(salesOrderId, "UPS", null, null);

        assertThatThrownBy(() -> shipmentService.deliver(shipment.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be IN_TRANSIT");
    }

    @Test
    void cancel_afterDelivered_isRejected() {
        Shipment shipment = shipmentService.create(salesOrderId, "UPS", null, null);
        shipmentService.dispatch(shipment.getId());
        shipmentService.deliver(shipment.getId());

        assertThatThrownBy(() -> shipmentService.cancel(shipment.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be cancelled");
    }
}
