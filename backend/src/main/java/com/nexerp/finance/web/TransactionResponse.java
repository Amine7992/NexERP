package com.nexerp.finance.web;

import com.nexerp.finance.domain.Transaction;
import com.nexerp.finance.domain.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        TransactionType type,
        BigDecimal amount,
        String description,
        String referenceType,
        UUID referenceId,
        Instant occurredAt
) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getDescription(),
                transaction.getReferenceType(),
                transaction.getReferenceId(),
                transaction.getOccurredAt()
        );
    }
}
