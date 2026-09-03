package com.nexerp.suppliers.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.suppliers.domain.SupplierStatus;
import com.nexerp.suppliers.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('purchases.view')")
    public PageResponse<SupplierResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SupplierStatus status,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(supplierService.list(search, status, pageable), SupplierResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('purchases.view')")
    public SupplierResponse get(@PathVariable UUID id) {
        return SupplierResponse.from(supplierService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('purchases.create')")
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody CreateSupplierRequest request) {
        SupplierResponse response = SupplierResponse.from(
                supplierService.create(request.name(), request.email(), request.phone(), request.addresses()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('purchases.update')")
    public SupplierResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateSupplierRequest request) {
        return SupplierResponse.from(supplierService.update(id, request.name(), request.email(), request.phone(),
                request.status(), request.addresses()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('purchases.update')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        supplierService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
