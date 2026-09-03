package com.nexerp.inventory;

import com.nexerp.common.exception.ApiException;
import com.nexerp.inventory.domain.Inventory;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.InventoryMovementRepository;
import com.nexerp.inventory.repository.ProductRepository;
import com.nexerp.inventory.repository.WarehouseRepository;
import com.nexerp.inventory.service.InventoryService;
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
 * Exercises the actual stock-quantity math and invariants in
 * InventoryService, not just that the endpoints respond - this is the
 * module where an off-by-one or a missed validation shows up as wrong
 * physical stock, which is the kind of bug worth a real test for.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InventoryServiceTest {

    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private InventoryMovementRepository movementRepository;

    private UUID productId;
    private UUID warehouseAId;
    private UUID warehouseBId;

    @BeforeEach
    void seed() {
        Product product = productRepository.save(new Product(
                "SKU-" + UUID.randomUUID(), "Test Widget", null, null, "unit",
                BigDecimal.TEN, BigDecimal.valueOf(19.99), 5));
        productId = product.getId();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Warehouse warehouseA = warehouseRepository.save(new Warehouse("Warehouse A", "WH-A-" + suffix, null));
        Warehouse warehouseB = warehouseRepository.save(new Warehouse("Warehouse B", "WH-B-" + suffix, null));
        warehouseAId = warehouseA.getId();
        warehouseBId = warehouseB.getId();
    }

    @Test
    void stockIn_thenStockOut_updatesQuantityOnHand() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(100), "initial receipt");
        Inventory afterIn = inventoryService.stockOut(productId, warehouseAId, BigDecimal.valueOf(30), "sold");

        assertThat(afterIn.getQuantityOnHand()).isEqualByComparingTo("70");
    }

    @Test
    void stockOut_beyondOnHand_isRejected() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(10), "initial receipt");

        assertThatThrownBy(() ->
                inventoryService.stockOut(productId, warehouseAId, BigDecimal.valueOf(11), "too many"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void transfer_movesStockBetweenWarehouses_andLinksBothMovementRows() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(50), "initial receipt");

        inventoryService.transfer(productId, warehouseAId, warehouseBId, BigDecimal.valueOf(20), "rebalance");

        Inventory source = inventoryService.listStock(productId, warehouseAId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);
        Inventory destination = inventoryService.listStock(productId, warehouseBId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().get(0);

        assertThat(source.getQuantityOnHand()).isEqualByComparingTo("30");
        assertThat(destination.getQuantityOnHand()).isEqualByComparingTo("20");

        List<UUID> transferGroupIds = movementRepository.findAll().stream()
                .map(m -> m.getTransferGroupId())
                .filter(id -> id != null)
                .distinct()
                .toList();
        assertThat(transferGroupIds).hasSize(1);
    }

    @Test
    void transfer_withInsufficientAvailableStock_isRejected() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(10), "initial receipt");

        assertThatThrownBy(() ->
                inventoryService.transfer(productId, warehouseAId, warehouseBId, BigDecimal.valueOf(11), "too many"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Insufficient available stock");
    }

    @Test
    void reserve_beyondAvailableStock_isRejected() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(10), "initial receipt");

        assertThatThrownBy(() ->
                inventoryService.reserve(productId, warehouseAId, BigDecimal.valueOf(11), "order hold"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Insufficient available stock");
    }

    @Test
    void reserve_thenRelease_returnsStockToAvailable() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(10), "initial receipt");
        inventoryService.reserve(productId, warehouseAId, BigDecimal.valueOf(4), "order hold");

        Inventory afterRelease = inventoryService.releaseReservation(productId, warehouseAId, BigDecimal.valueOf(4), "order cancelled");

        assertThat(afterRelease.getQuantityReserved()).isEqualByComparingTo("0");
        assertThat(afterRelease.getAvailable()).isEqualByComparingTo("10");
    }

    @Test
    void adjust_withNegativeDelta_decreasesStock() {
        inventoryService.stockIn(productId, warehouseAId, BigDecimal.valueOf(10), "initial receipt");

        Inventory afterAdjustment = inventoryService.adjust(productId, warehouseAId, BigDecimal.valueOf(-3), "cycle count correction");

        assertThat(afterAdjustment.getQuantityOnHand()).isEqualByComparingTo("7");
    }

    @Test
    void adjust_withZeroDelta_isRejected() {
        assertThatThrownBy(() -> inventoryService.adjust(productId, warehouseAId, BigDecimal.ZERO, "no-op"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be zero");
    }
}
