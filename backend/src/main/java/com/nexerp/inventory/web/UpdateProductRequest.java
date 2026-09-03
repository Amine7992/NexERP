package com.nexerp.inventory.web;

import com.nexerp.inventory.domain.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description,
        UUID categoryId,
        @NotBlank @Size(max = 20) String unitOfMeasure,
        @NotNull @DecimalMin(value = "0", inclusive = true) BigDecimal costPrice,
        @NotNull @DecimalMin(value = "0", inclusive = true) BigDecimal unitPrice,
        @Min(0) int reorderPoint,
        @NotNull ProductStatus status
) {
}
