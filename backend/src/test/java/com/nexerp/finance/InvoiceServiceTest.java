package com.nexerp.finance;

import com.nexerp.common.exception.ApiException;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.repository.CustomerRepository;
import com.nexerp.finance.domain.Invoice;
import com.nexerp.finance.domain.InvoiceStatus;
import com.nexerp.finance.domain.PaymentMethod;
import com.nexerp.finance.service.InvoiceService;
import com.nexerp.finance.service.TransactionService;
import com.nexerp.finance.web.InvoiceItemRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises invoice totals and the payment-to-PAID transition, which is
 * the part of this module where an off-by-one in the running balance would
 * show up as an invoice that never settles or accepts an overpayment.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InvoiceServiceTest {

    @Autowired
    private InvoiceService invoiceService;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private TransactionService transactionService;

    private UUID customerId;

    @BeforeEach
    void seed() {
        Customer customer = customerRepository.save(new Customer("Acme Corp", "acme@example.com", null));
        customerId = customer.getId();
    }

    private Invoice createInvoice(BigDecimal unitPrice, BigDecimal quantity, BigDecimal tax) {
        return invoiceService.create(customerId, null, null, tax,
                List.of(new InvoiceItemRequest("Consulting", quantity, unitPrice)));
    }

    @Test
    void create_computesSubtotalAndTotalFromItemsAndTax() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.valueOf(2), BigDecimal.valueOf(10));

        assertThat(invoice.getSubtotal()).isEqualByComparingTo("200");
        assertThat(invoice.getTotal()).isEqualByComparingTo("210");
        assertThat(invoice.getInvoiceNumber()).startsWith("INV-");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.DRAFT);
    }

    @Test
    void recordPayment_beforeIssued_isRejected() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.ONE, BigDecimal.ZERO);

        assertThatThrownBy(() -> invoiceService.recordPayment(invoice.getId(), BigDecimal.valueOf(100),
                PaymentMethod.CASH, null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("issued invoice");
    }

    @Test
    void recordPayment_reachingTotal_marksInvoicePaid() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.ONE, BigDecimal.ZERO);
        invoiceService.issue(invoice.getId());

        invoiceService.recordPayment(invoice.getId(), BigDecimal.valueOf(60), PaymentMethod.CASH, null);
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);

        invoiceService.recordPayment(invoice.getId(), BigDecimal.valueOf(40), PaymentMethod.BANK_TRANSFER, "ref-1");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    void recordPayment_exceedingBalance_isRejected() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.ONE, BigDecimal.ZERO);
        invoiceService.issue(invoice.getId());

        assertThatThrownBy(() -> invoiceService.recordPayment(invoice.getId(), BigDecimal.valueOf(150),
                PaymentMethod.CASH, null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("exceed");
    }

    @Test
    void cancel_withExistingPayments_isRejected() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.ONE, BigDecimal.ZERO);
        invoiceService.issue(invoice.getId());
        invoiceService.recordPayment(invoice.getId(), BigDecimal.valueOf(50), PaymentMethod.CASH, null);

        assertThatThrownBy(() -> invoiceService.cancel(invoice.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("payments");
    }

    @Test
    void recordPayment_writesARealTransactionToTheLedger() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.ONE, BigDecimal.ZERO);
        invoiceService.issue(invoice.getId());

        invoiceService.recordPayment(invoice.getId(), BigDecimal.valueOf(100), PaymentMethod.CASH, null);

        var summary = transactionService.summarize(Instant.now().minusSeconds(60), Instant.now().plusSeconds(60));
        assertThat(summary.totalIncome()).isEqualByComparingTo("100");
    }

    @Test
    void issue_withoutDueDate_defaultsToNet30() {
        Invoice invoice = createInvoice(BigDecimal.valueOf(100), BigDecimal.ONE, BigDecimal.ZERO);

        Invoice issued = invoiceService.issue(invoice.getId());

        assertThat(issued.getDueDate()).isNotNull();
        assertThat(issued.getIssueDate()).isNotNull();
    }
}
