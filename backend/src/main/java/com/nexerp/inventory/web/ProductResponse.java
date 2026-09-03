package com.nexerp.inventory.web;

import com.nexerp.inventory.domain.Product;
import com.nexerp.inventory.domain.ProductStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String description,
        UUID categoryId,
        String categoryName,
        String unitOfMeasure,
        BigDecimal costPrice,
        BigDecimal unitPrice,
        int reorderPoint,
        ProductStatus status,
        Instant createdAt
) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory() == null ? null : product.getCategory().getId(),
                product.getCategory() == null ? null : product.getCategory().getName(),
                product.getUnitOfMeasure(),
                product.getCostPrice(),
                product.getUnitPrice(),
                product.getReorderPoint(),
                product.getStatus(),
                product.getCreatedAt()
        );
    }
}
