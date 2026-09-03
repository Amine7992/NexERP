package com.nexerp.purchases.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.purchases.domain.PurchaseOrderStatus;
import com.nexerp.purchases.service.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('purchases.view')")
    public PageResponse<PurchaseOrderResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(required = false) UUID supplierId,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(purchaseOrderService.list(search, status, supplierId, pageable),
                PurchaseOrderResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('purchases.view')")
    public PurchaseOrderResponse get(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('purchases.create')")
    public ResponseEntity<PurchaseOrderResponse> create(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        PurchaseOrderResponse response = PurchaseOrderResponse.from(purchaseOrderService.create(
                request.supplierId(), request.warehouseId(), request.notes(), request.items()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('purchases.update')")
    public PurchaseOrderResponse update(@PathVariable UUID id, @Valid @RequestBody UpdatePurchaseOrderRequest request) {
        return PurchaseOrderResponse.from(purchaseOrderService.update(
                id, request.warehouseId(), request.notes(), request.items()));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('purchases.update')")
    public PurchaseOrderResponse submit(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.submit(id));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('purchases.approve')")
    public PurchaseOrderResponse approve(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.approve(id));
    }

    @PostMapping("/{id}/mark-ordered")
    @PreAuthorize("hasAuthority('purchases.update')")
    public PurchaseOrderResponse markOrdered(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.markOrdered(id));
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAuthority('purchases.update')")
    public PurchaseOrderResponse receive(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.receive(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('purchases.update')")
    public PurchaseOrderResponse complete(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('purchases.update')")
    public PurchaseOrderResponse cancel(@PathVariable UUID id) {
        return PurchaseOrderResponse.from(purchaseOrderService.cancel(id));
    }
}
