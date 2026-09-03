package com.nexerp.finance.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.finance.domain.Expense;
import com.nexerp.finance.domain.ExpenseCategory;
import com.nexerp.finance.domain.ExpenseStatus;
import com.nexerp.finance.domain.TransactionType;
import com.nexerp.finance.repository.ExpenseRepository;
import com.nexerp.notifications.domain.NotificationType;
import com.nexerp.notifications.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Owns the expense approval lifecycle: DRAFT -> SUBMITTED -> APPROVED or
 * REJECTED -> (if approved) PAID, or CANCELLED any time before payment.
 * Only markPaid ever writes to the transactions ledger - everything before
 * that is a commitment, not money that has actually left the business.
 */
@Service
@Transactional
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final TransactionService transactionService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public ExpenseService(ExpenseRepository expenseRepository, TransactionService transactionService,
                           NotificationService notificationService, AuditService auditService,
                           OrderNumberGenerator orderNumberGenerator) {
        this.expenseRepository = expenseRepository;
        this.transactionService = transactionService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<Expense> list(String search, ExpenseCategory category, ExpenseStatus status, Pageable pageable) {
        Specification<Expense> spec = Specification.allOf(
                category == null ? null : (root, query, cb) -> cb.equal(root.get("category"), category),
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                (search == null || search.isBlank()) ? null : (root, query, cb) -> cb.or(
                        cb.like(cb.lower(root.get("expenseNumber")), "%" + search.toLowerCase() + "%"),
                        cb.like(cb.lower(root.get("description")), "%" + search.toLowerCase() + "%"))
        );
        return expenseRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Expense get(UUID id) {
        return expenseRepository.findById(id).orElseThrow(() -> ApiException.notFound("Expense not found"));
    }

    public Expense create(ExpenseCategory category, String description, BigDecimal amount, LocalDate expenseDate,
                           String notes) {
        String expenseNumber = orderNumberGenerator.generate("EXP", expenseRepository::countByExpenseNumberStartingWith);
        Expense saved = expenseRepository.save(new Expense(expenseNumber, category, description, amount, expenseDate, notes));
        audit(saved.getId(), AuditAction.EXPENSE_CREATED);
        return saved;
    }

    public Expense update(UUID id, ExpenseCategory category, String description, BigDecimal amount,
                           LocalDate expenseDate, String notes) {
        Expense expense = get(id);
        requireStatus(expense, ExpenseStatus.DRAFT, "updated");
        expense.setCategory(category);
        expense.setDescription(description);
        expense.setAmount(amount);
        expense.setExpenseDate(expenseDate);
        expense.setNotes(notes);
        audit(id, AuditAction.EXPENSE_UPDATED);
        return expense;
    }

    public Expense submit(UUID id) {
        Expense expense = get(id);
        requireStatus(expense, ExpenseStatus.DRAFT, "submitted");
        expense.setSubmittedBy(CurrentUser.id().orElse(null));
        expense.setStatus(ExpenseStatus.SUBMITTED);
        audit(id, AuditAction.EXPENSE_SUBMITTED);
        return expense;
    }

    public Expense approve(UUID id) {
        Expense expense = get(id);
        requireStatus(expense, ExpenseStatus.SUBMITTED, "approved");
        expense.setApprovedBy(CurrentUser.id().orElse(null));
        expense.setStatus(ExpenseStatus.APPROVED);
        if (expense.getSubmittedBy() != null) {
            notificationService.notify(expense.getSubmittedBy(), NotificationType.EXPENSE_APPROVED,
                    "Expense approved", "Your expense " + expense.getExpenseNumber() + " was approved.",
                    "/finance/expenses/" + expense.getId());
        }
        audit(id, AuditAction.EXPENSE_APPROVED);
        return expense;
    }

    public Expense reject(UUID id, String reason) {
        Expense expense = get(id);
        requireStatus(expense, ExpenseStatus.SUBMITTED, "rejected");
        expense.setApprovedBy(CurrentUser.id().orElse(null));
        expense.setStatus(ExpenseStatus.REJECTED);
        if (reason != null && !reason.isBlank()) {
            expense.setNotes(reason);
        }
        if (expense.getSubmittedBy() != null) {
            notificationService.notify(expense.getSubmittedBy(), NotificationType.EXPENSE_REJECTED,
                    "Expense rejected", "Your expense " + expense.getExpenseNumber() + " was rejected."
                            + (reason != null && !reason.isBlank() ? " Reason: " + reason : ""),
                    "/finance/expenses/" + expense.getId());
        }
        audit(id, AuditAction.EXPENSE_REJECTED);
        return expense;
    }

    public Expense markPaid(UUID id) {
        Expense expense = get(id);
        requireStatus(expense, ExpenseStatus.APPROVED, "marked paid");
        Instant now = Instant.now();
        expense.setPaidAt(now);
        expense.setStatus(ExpenseStatus.PAID);
        transactionService.record(TransactionType.EXPENSE, expense.getAmount(),
                "Expense " + expense.getExpenseNumber() + " - " + expense.getDescription(), "EXPENSE", id, now);
        audit(id, AuditAction.EXPENSE_PAID);
        return expense;
    }

    public Expense cancel(UUID id) {
        Expense expense = get(id);
        if (expense.getStatus() != ExpenseStatus.DRAFT && expense.getStatus() != ExpenseStatus.SUBMITTED
                && expense.getStatus() != ExpenseStatus.APPROVED) {
            throw ApiException.conflict("Expense cannot be cancelled once it is " + expense.getStatus());
        }
        expense.setStatus(ExpenseStatus.CANCELLED);
        audit(id, AuditAction.EXPENSE_CANCELLED);
        return expense;
    }

    private void requireStatus(Expense expense, ExpenseStatus expected, String actionDescription) {
        if (expense.getStatus() != expected) {
            throw ApiException.conflict("Expense must be " + expected + " to be " + actionDescription
                    + " (currently " + expense.getStatus() + ")");
        }
    }

    private void audit(UUID expenseId, AuditAction action) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), action, "Expense", expenseId.toString(), null);
    }
}
