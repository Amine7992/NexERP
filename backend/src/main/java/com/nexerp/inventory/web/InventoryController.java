package com.nexerp.inventory.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('inventory.view')")
    public PageResponse<InventoryResponse> listStock(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) UUID warehouseId,
            @PageableDefault(size = 25) Pageable pageable) {
        return PageResponse.of(inventoryService.listStock(productId, warehouseId, pageable), InventoryResponse::from);
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAuthority('inventory.view')")
    public List<InventoryResponse> lowStock() {
        return inventoryService.lowStock().stream().map(InventoryResponse::from).toList();
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAuthority('inventory.view')")
    public PageResponse<InventoryMovementResponse> listMovements(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) UUID warehouseId,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(inventoryService.listMovements(productId, warehouseId, pageable),
                InventoryMovementResponse::from);
    }

    @PostMapping("/stock-in")
    @PreAuthorize("hasAuthority('inventory.update')")
    public InventoryResponse stockIn(@Valid @RequestBody StockQuantityRequest request) {
        return InventoryResponse.from(inventoryService.stockIn(
                request.productId(), request.warehouseId(), request.quantity(), request.reason()));
    }

    @PostMapping("/stock-out")
    @PreAuthorize("hasAuthority('inventory.update')")
    public InventoryResponse stockOut(@Valid @RequestBody StockQuantityRequest request) {
        return InventoryResponse.from(inventoryService.stockOut(
                request.productId(), request.warehouseId(), request.quantity(), request.reason()));
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAuthority('inventory.update')")
    public ResponseEntity<Void> transfer(@Valid @RequestBody TransferRequest request) {
        inventoryService.transfer(request.productId(), request.sourceWarehouseId(),
                request.destinationWarehouseId(), request.quantity(), request.reason());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAuthority('inventory.update')")
    public InventoryResponse adjust(@Valid @RequestBody AdjustmentRequest request) {
        return InventoryResponse.from(inventoryService.adjust(
                request.productId(), request.warehouseId(), request.delta(), request.reason()));
    }

    @PostMapping("/reserve")
    @PreAuthorize("hasAuthority('inventory.update')")
    public InventoryResponse reserve(@Valid @RequestBody StockQuantityRequest request) {
        return InventoryResponse.from(inventoryService.reserve(
                request.productId(), request.warehouseId(), request.quantity(), request.reason()));
    }

    @PostMapping("/release-reservation")
    @PreAuthorize("hasAuthority('inventory.update')")
    public InventoryResponse releaseReservation(@Valid @RequestBody StockQuantityRequest request) {
        return InventoryResponse.from(inventoryService.releaseReservation(
                request.productId(), request.warehouseId(), request.quantity(), request.reason()));
    }
}
