package com.nexerp.inventory.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.inventory.domain.Inventory;
import com.nexerp.inventory.domain.InventoryMovement;
import com.nexerp.inventory.domain.MovementType;
import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.InventoryMovementRepository;
import com.nexerp.inventory.repository.InventoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * The only code path allowed to change stock quantities. Every mutation
 * here does two things atomically: updates the materialized Inventory row
 * and appends the InventoryMovement row that explains why - so the two can
 * never drift apart, and "why is stock at X" always has an answer.
 */
@Service
@Transactional
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryMovementRepository movementRepository;
    private final ProductService productService;
    private final WarehouseService warehouseService;
    private final AuditService auditService;

    public InventoryService(InventoryRepository inventoryRepository, InventoryMovementRepository movementRepository,
                             ProductService productService, WarehouseService warehouseService,
                             AuditService auditService) {
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.productService = productService;
        this.warehouseService = warehouseService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Inventory> listStock(UUID productId, UUID warehouseId, Pageable pageable) {
        Specification<Inventory> spec = Specification.allOf(
                productId == null ? null : (root, query, cb) -> cb.equal(root.get("product").get("id"), productId),
                warehouseId == null ? null : (root, query, cb) -> cb.equal(root.get("warehouse").get("id"), warehouseId)
        );
        Page<Inventory> page = inventoryRepository.findAll(spec, pageable);
        inventoryRepository.findAllWithProductAndWarehouseByIdIn(page.getContent().stream().map(Inventory::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public List<Inventory> lowStock() {
        return inventoryRepository.findLowStock();
    }

    @Transactional(readOnly = true)
    public Page<InventoryMovement> listMovements(UUID productId, UUID warehouseId, Pageable pageable) {
        Specification<InventoryMovement> spec = Specification.allOf(
                productId == null ? null : (root, query, cb) -> cb.equal(root.get("productId"), productId),
                warehouseId == null ? null : (root, query, cb) -> cb.equal(root.get("warehouseId"), warehouseId)
        );
        return movementRepository.findAll(spec, pageable);
    }

    public Inventory stockIn(UUID productId, UUID warehouseId, BigDecimal quantity, String reason) {
        requirePositive(quantity);
        Inventory inventory = getOrCreate(productId, warehouseId);
        inventory.increaseOnHand(quantity);
        recordMovement(productId, warehouseId, MovementType.STOCK_IN, quantity, null, reason);
        return inventory;
    }

    public Inventory stockOut(UUID productId, UUID warehouseId, BigDecimal quantity, String reason) {
        requirePositive(quantity);
        Inventory inventory = getOrCreate(productId, warehouseId);
        inventory.decreaseOnHand(quantity);
        recordMovement(productId, warehouseId, MovementType.STOCK_OUT, quantity, null, reason);
        return inventory;
    }

    public void transfer(UUID productId, UUID sourceWarehouseId, UUID destWarehouseId, BigDecimal quantity, String reason) {
        requirePositive(quantity);
        if (sourceWarehouseId.equals(destWarehouseId)) {
            throw ApiException.badRequest("Source and destination warehouses must be different");
        }
        Inventory source = getOrCreate(productId, sourceWarehouseId);
        if (source.getAvailable().compareTo(quantity) < 0) {
            throw ApiException.conflict("Insufficient available stock at the source warehouse to transfer");
        }
        Inventory destination = getOrCreate(productId, destWarehouseId);

        source.decreaseOnHand(quantity);
        destination.increaseOnHand(quantity);

        UUID transferGroupId = UUID.randomUUID();
        recordMovement(productId, sourceWarehouseId, MovementType.TRANSFER_OUT, quantity, transferGroupId, reason);
        recordMovement(productId, destWarehouseId, MovementType.TRANSFER_IN, quantity, transferGroupId, reason);
    }

    public Inventory adjust(UUID productId, UUID warehouseId, BigDecimal delta, String reason) {
        if (delta.signum() == 0) {
            throw ApiException.badRequest("Adjustment quantity cannot be zero");
        }
        Inventory inventory = getOrCreate(productId, warehouseId);
        BigDecimal magnitude = delta.abs();
        if (delta.signum() > 0) {
            inventory.increaseOnHand(magnitude);
            recordMovement(productId, warehouseId, MovementType.ADJUSTMENT_INCREASE, magnitude, null, reason);
        } else {
            inventory.decreaseOnHand(magnitude);
            recordMovement(productId, warehouseId, MovementType.ADJUSTMENT_DECREASE, magnitude, null, reason);
        }
        return inventory;
    }

    public Inventory reserve(UUID productId, UUID warehouseId, BigDecimal quantity, String reason) {
        requirePositive(quantity);
        Inventory inventory = getOrCreate(productId, warehouseId);
        inventory.increaseReserved(quantity);
        recordMovement(productId, warehouseId, MovementType.RESERVATION, quantity, null, reason);
        return inventory;
    }

    public Inventory releaseReservation(UUID productId, UUID warehouseId, BigDecimal quantity, String reason) {
        requirePositive(quantity);
        Inventory inventory = getOrCreate(productId, warehouseId);
        inventory.decreaseReserved(quantity);
        recordMovement(productId, warehouseId, MovementType.RESERVATION_RELEASE, quantity, null, reason);
        return inventory;
    }

    private Inventory getOrCreate(UUID productId, UUID warehouseId) {
        return inventoryRepository.findByProductIdAndWarehouseId(productId, warehouseId)
                .orElseGet(() -> {
                    Product product = productService.get(productId);
                    Warehouse warehouse = warehouseService.get(warehouseId);
                    return inventoryRepository.save(new Inventory(product, warehouse));
                });
    }

    private void recordMovement(UUID productId, UUID warehouseId, MovementType type, BigDecimal quantity,
                                 UUID transferGroupId, String reason) {
        UUID actorId = CurrentUser.id().orElse(null);
        movementRepository.save(new InventoryMovement(productId, warehouseId, type, quantity, transferGroupId,
                reason, actorId));
        auditService.recordSuccess(actorId, AuditAction.STOCK_MOVEMENT_RECORDED, "Product", productId.toString(),
                null);
    }

    private void requirePositive(BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            throw ApiException.badRequest("Quantity must be greater than zero");
        }
    }
}
