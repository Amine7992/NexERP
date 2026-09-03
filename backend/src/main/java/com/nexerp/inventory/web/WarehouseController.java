package com.nexerp.inventory.web;

import com.nexerp.inventory.service.WarehouseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('inventory.view')")
    public List<WarehouseResponse> list() {
        return warehouseService.list().stream().map(WarehouseResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.view')")
    public WarehouseResponse get(@PathVariable UUID id) {
        return WarehouseResponse.from(warehouseService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('inventory.create')")
    public ResponseEntity<WarehouseResponse> create(@Valid @RequestBody CreateWarehouseRequest request) {
        WarehouseResponse response = WarehouseResponse.from(
                warehouseService.create(request.name(), request.code(), request.address()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.update')")
    public WarehouseResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateWarehouseRequest request) {
        return WarehouseResponse.from(
                warehouseService.update(id, request.name(), request.address(), request.active()));
    }
}
