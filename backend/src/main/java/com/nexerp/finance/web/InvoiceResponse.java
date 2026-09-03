package com.nexerp.finance.web;

import com.nexerp.finance.domain.Invoice;
import com.nexerp.finance.domain.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        String invoiceNumber,
        UUID salesOrderId,
        UUID customerId,
        String customerName,
        InvoiceStatus status,
        Instant issueDate,
        Instant dueDate,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal total,
        List<InvoiceItemResponse> items,
        Instant createdAt
) {
    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getSalesOrder() == null ? null : invoice.getSalesOrder().getId(),
                invoice.getCustomer().getId(),
                invoice.getCustomer().getName(),
                invoice.getStatus(),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getSubtotal(),
                invoice.getTax(),
                invoice.getTotal(),
                invoice.getItems().stream().map(InvoiceItemResponse::from).toList(),
                invoice.getCreatedAt()
        );
    }
}
