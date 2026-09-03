package com.nexerp.finance.web;

import com.nexerp.finance.domain.Payment;
import com.nexerp.finance.domain.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID invoiceId,
        BigDecimal amount,
        PaymentMethod method,
        String reference,
        Instant paidAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getInvoiceId(), payment.getAmount(),
                payment.getMethod(), payment.getReference(), payment.getPaidAt());
    }
}
