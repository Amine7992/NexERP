package com.nexerp.finance;

import com.nexerp.common.exception.ApiException;
import com.nexerp.finance.domain.Expense;
import com.nexerp.finance.domain.ExpenseCategory;
import com.nexerp.finance.domain.ExpenseStatus;
import com.nexerp.finance.service.ExpenseService;
import com.nexerp.finance.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the expense approval lifecycle and its one real side effect:
 * marking an expense paid must, and only then, write a real entry to the
 * transactions ledger - this is the module where a bug would either lose
 * real spend from the ledger or fabricate a transaction for money that
 * never actually left the business.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ExpenseServiceTest {

    @Autowired
    private ExpenseService expenseService;
    @Autowired
    private TransactionService transactionService;

    private Expense createExpense() {
        return expenseService.create(ExpenseCategory.OFFICE_SUPPLIES, "Printer paper", BigDecimal.valueOf(45.50),
                LocalDate.now(), null);
    }

    @Test
    void create_generatesExpenseNumberAndDefaultsToDraft() {
        Expense expense = createExpense();

        assertThat(expense.getExpenseNumber()).startsWith("EXP-");
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.DRAFT);
    }

    @Test
    void fullLifecycle_reachesPaid_andWritesTransaction() {
        Expense expense = createExpense();
        expenseService.submit(expense.getId());
        expenseService.approve(expense.getId());

        expenseService.markPaid(expense.getId());

        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.PAID);
        assertThat(expense.getPaidAt()).isNotNull();

        var summary = transactionService.summarize(Instant.now().minusSeconds(60), Instant.now().plusSeconds(60));
        assertThat(summary.totalExpense()).isEqualByComparingTo("45.50");
    }

    @Test
    void markPaid_beforeApproved_isRejected() {
        Expense expense = createExpense();
        expenseService.submit(expense.getId());

        assertThatThrownBy(() -> expenseService.markPaid(expense.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be APPROVED");
    }

    @Test
    void reject_setsStatusAndStoresReason() {
        Expense expense = createExpense();
        expenseService.submit(expense.getId());

        Expense rejected = expenseService.reject(expense.getId(), "Not a business expense");

        assertThat(rejected.getStatus()).isEqualTo(ExpenseStatus.REJECTED);
        assertThat(rejected.getNotes()).isEqualTo("Not a business expense");
    }

    @Test
    void cancel_afterPaid_isRejected() {
        Expense expense = createExpense();
        expenseService.submit(expense.getId());
        expenseService.approve(expense.getId());
        expenseService.markPaid(expense.getId());

        assertThatThrownBy(() -> expenseService.cancel(expense.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot be cancelled");
    }

    @Test
    void update_afterSubmitted_isRejected() {
        Expense expense = createExpense();
        expenseService.submit(expense.getId());

        assertThatThrownBy(() -> expenseService.update(expense.getId(), ExpenseCategory.TRAVEL, "Changed",
                BigDecimal.TEN, LocalDate.now(), null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must be DRAFT");
    }

    @Test
    void list_filtersByStatus() {
        Expense draft = createExpense();

        var page = expenseService.list(null, null, ExpenseStatus.DRAFT, Pageable.unpaged());

        assertThat(page.getContent()).extracting(Expense::getId).contains(draft.getId());
    }
}
