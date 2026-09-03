package com.nexerp.sales.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.sales.domain.SalesOrderStatus;
import com.nexerp.sales.service.SalesOrderService;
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
@RequestMapping("/api/v1/sales-orders")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('sales.view')")
    public PageResponse<SalesOrderResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SalesOrderStatus status,
            @RequestParam(required = false) UUID customerId,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(salesOrderService.list(search, status, customerId, pageable), SalesOrderResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('sales.view')")
    public SalesOrderResponse get(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<SalesOrderResponse> create(@Valid @RequestBody CreateSalesOrderRequest request) {
        SalesOrderResponse response = SalesOrderResponse.from(salesOrderService.create(
                request.customerId(), request.warehouseId(), request.notes(), request.items()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('sales.update')")
    public SalesOrderResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateSalesOrderRequest request) {
        return SalesOrderResponse.from(salesOrderService.update(
                id, request.warehouseId(), request.notes(), request.items()));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('sales.update')")
    public SalesOrderResponse confirm(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.confirm(id));
    }

    @PostMapping("/{id}/process")
    @PreAuthorize("hasAuthority('sales.update')")
    public SalesOrderResponse process(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.process(id));
    }

    @PostMapping("/{id}/ship")
    @PreAuthorize("hasAuthority('sales.update')")
    public SalesOrderResponse ship(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.ship(id));
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAuthority('sales.update')")
    public SalesOrderResponse deliver(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.deliver(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('sales.update')")
    public SalesOrderResponse complete(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('sales.cancel')")
    public SalesOrderResponse cancel(@PathVariable UUID id) {
        return SalesOrderResponse.from(salesOrderService.cancel(id));
    }
}
