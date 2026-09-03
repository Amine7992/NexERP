package com.nexerp.production.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.production.domain.ProductionOrderStatus;
import com.nexerp.production.service.ProductionOrderService;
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
@RequestMapping("/api/v1/production-orders")
public class ProductionOrderController {

    private final ProductionOrderService productionOrderService;

    public ProductionOrderController(ProductionOrderService productionOrderService) {
        this.productionOrderService = productionOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('production.view')")
    public PageResponse<ProductionOrderResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ProductionOrderStatus status,
            @RequestParam(required = false) UUID productId,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(productionOrderService.list(search, status, productId, pageable),
                ProductionOrderResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('production.view')")
    public ProductionOrderResponse get(@PathVariable UUID id) {
        return ProductionOrderResponse.from(productionOrderService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('production.create')")
    public ResponseEntity<ProductionOrderResponse> create(@Valid @RequestBody CreateProductionOrderRequest request) {
        ProductionOrderResponse response = ProductionOrderResponse.from(productionOrderService.create(
                request.productId(), request.warehouseId(), request.quantity(), request.startDate(),
                request.notes(), request.items()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('production.update')")
    public ProductionOrderResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductionOrderRequest request) {
        return ProductionOrderResponse.from(productionOrderService.update(id, request.warehouseId(),
                request.quantity(), request.startDate(), request.notes(), request.items()));
    }

    @PostMapping("/{id}/plan")
    @PreAuthorize("hasAuthority('production.update')")
    public ProductionOrderResponse plan(@PathVariable UUID id) {
        return ProductionOrderResponse.from(productionOrderService.plan(id));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAuthority('production.update')")
    public ProductionOrderResponse start(@PathVariable UUID id) {
        return ProductionOrderResponse.from(productionOrderService.start(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('production.update')")
    public ProductionOrderResponse complete(@PathVariable UUID id) {
        return ProductionOrderResponse.from(productionOrderService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('production.update')")
    public ProductionOrderResponse cancel(@PathVariable UUID id) {
        return ProductionOrderResponse.from(productionOrderService.cancel(id));
    }
}
