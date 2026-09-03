package com.nexerp.inventory.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.inventory.domain.ProductStatus;
import com.nexerp.inventory.service.ProductService;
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
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('inventory.view')")
    public PageResponse<ProductResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ProductStatus status,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(productService.list(search, categoryId, status, pageable), ProductResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.view')")
    public ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(productService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('inventory.create')")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse response = ProductResponse.from(productService.create(
                request.sku(), request.name(), request.description(), request.categoryId(),
                request.unitOfMeasure(), request.costPrice(), request.unitPrice(), request.reorderPoint()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.update')")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
        return ProductResponse.from(productService.update(id, request.name(), request.description(),
                request.categoryId(), request.unitOfMeasure(), request.costPrice(), request.unitPrice(),
                request.reorderPoint(), request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('inventory.delete')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
