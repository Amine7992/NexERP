package com.nexerp.finance.web;

import com.nexerp.finance.domain.Expense;
import com.nexerp.finance.domain.ExpenseCategory;
import com.nexerp.finance.domain.ExpenseStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ExpenseResponse(
        UUID id,
        String expenseNumber,
        ExpenseCategory category,
        String description,
        BigDecimal amount,
        LocalDate expenseDate,
        ExpenseStatus status,
        UUID submittedBy,
        UUID approvedBy,
        Instant paidAt,
        String notes,
        Instant createdAt
) {
    public static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getExpenseNumber(),
                expense.getCategory(),
                expense.getDescription(),
                expense.getAmount(),
                expense.getExpenseDate(),
                expense.getStatus(),
                expense.getSubmittedBy(),
                expense.getApprovedBy(),
                expense.getPaidAt(),
                expense.getNotes(),
                expense.getCreatedAt()
        );
    }
}
