package com.nexerp.finance.web;

import com.nexerp.finance.service.TransactionService;

import java.math.BigDecimal;

public record TransactionSummaryResponse(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal net) {
    public static TransactionSummaryResponse from(TransactionService.TransactionSummary summary) {
        return new TransactionSummaryResponse(summary.totalIncome(), summary.totalExpense(), summary.net());
    }
}
