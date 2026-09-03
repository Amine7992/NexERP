package com.nexerp.finance.service;

import com.nexerp.finance.domain.Transaction;
import com.nexerp.finance.domain.TransactionType;
import com.nexerp.finance.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Owns the append-only transactions ledger. record() is called only from
 * the code paths where money actually moves - never exposed as a
 * standalone "create a transaction" endpoint - so this ledger can never
 * hold an entry that doesn't correspond to something real.
 */
@Service
@Transactional
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Transaction record(TransactionType type, BigDecimal amount, String description, String referenceType,
                               UUID referenceId, Instant occurredAt) {
        return transactionRepository.save(
                new Transaction(type, amount, description, referenceType, referenceId, occurredAt));
    }

    @Transactional(readOnly = true)
    public Page<Transaction> list(TransactionType type, Instant from, Instant to, Pageable pageable) {
        Specification<Transaction> spec = Specification.allOf(
                type == null ? null : (root, query, cb) -> cb.equal(root.get("type"), type),
                from == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), from),
                to == null ? null : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("occurredAt"), to)
        );
        return transactionRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public TransactionSummary summarize(Instant from, Instant to) {
        BigDecimal income = transactionRepository.sumByTypeAndOccurredAtBetween(TransactionType.INCOME, from, to);
        BigDecimal expense = transactionRepository.sumByTypeAndOccurredAtBetween(TransactionType.EXPENSE, from, to);
        return new TransactionSummary(income, expense, income.subtract(expense));
    }

    public record TransactionSummary(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal net) {
    }
}
