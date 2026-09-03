package com.nexerp.finance.web;

import com.nexerp.finance.domain.InvoiceItem;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceItemResponse(
        UUID id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
    public static InvoiceItemResponse from(InvoiceItem item) {
        return new InvoiceItemResponse(item.getId(), item.getDescription(), item.getQuantity(),
                item.getUnitPrice(), item.getLineTotal());
    }
}
