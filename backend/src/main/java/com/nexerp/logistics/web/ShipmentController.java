package com.nexerp.logistics.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.logistics.domain.ShipmentStatus;
import com.nexerp.logistics.service.ShipmentService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipments")
public class ShipmentController {

    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('logistics.view')")
    public PageResponse<ShipmentResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ShipmentStatus status,
            @RequestParam(required = false) UUID salesOrderId,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(shipmentService.list(search, status, salesOrderId, pageable), ShipmentResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('logistics.view')")
    public ShipmentResponse get(@PathVariable UUID id) {
        return ShipmentResponse.from(shipmentService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('logistics.create')")
    public ResponseEntity<ShipmentResponse> create(@Valid @RequestBody CreateShipmentRequest request) {
        ShipmentResponse response = ShipmentResponse.from(shipmentService.create(request.salesOrderId(),
                request.carrier(), request.trackingNumber(), request.notes()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAuthority('logistics.update')")
    public ShipmentResponse dispatch(@PathVariable UUID id) {
        return ShipmentResponse.from(shipmentService.dispatch(id));
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAuthority('logistics.update')")
    public ShipmentResponse deliver(@PathVariable UUID id) {
        return ShipmentResponse.from(shipmentService.deliver(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('logistics.update')")
    public ShipmentResponse cancel(@PathVariable UUID id) {
        return ShipmentResponse.from(shipmentService.cancel(id));
    }
}
