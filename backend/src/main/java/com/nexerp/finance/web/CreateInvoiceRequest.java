package com.nexerp.finance.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Either salesOrderId is set and items is left null/empty (items are
 * copied from that order), or salesOrderId is null and items carries the
 * invoice's own lines - InvoiceService enforces this exclusivity.
 */
public record CreateInvoiceRequest(
        @NotNull UUID customerId,
        UUID salesOrderId,
        Instant dueDate,
        @DecimalMin(value = "0.00") BigDecimal tax,
        @Valid List<InvoiceItemRequest> items
) {
}
