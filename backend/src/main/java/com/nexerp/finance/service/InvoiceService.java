package com.nexerp.finance.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.OrderNumberGenerator;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.customers.domain.Customer;
import com.nexerp.customers.service.CustomerService;
import com.nexerp.finance.domain.Invoice;
import com.nexerp.finance.domain.InvoiceItem;
import com.nexerp.finance.domain.InvoiceStatus;
import com.nexerp.finance.domain.Payment;
import com.nexerp.finance.domain.PaymentMethod;
import com.nexerp.finance.domain.TransactionType;
import com.nexerp.finance.repository.InvoiceRepository;
import com.nexerp.finance.repository.PaymentRepository;
import com.nexerp.finance.web.InvoiceItemRequest;
import com.nexerp.sales.domain.SalesOrder;
import com.nexerp.sales.domain.SalesOrderItem;
import com.nexerp.sales.service.SalesOrderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Owns invoices and the payments recorded against them. An invoice is
 * either built from scratch (explicit line items) or generated from a
 * sales order (its lines are copied once, as a snapshot - later changes to
 * the order never rewrite an issued invoice). Payments accumulate until
 * they reach the invoice total, at which point the invoice is marked PAID
 * automatically; overpayment is rejected rather than tracked as credit.
 */
@Service
@Transactional
public class InvoiceService {

    private static final int DEFAULT_DUE_DAYS = 30;

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerService customerService;
    private final SalesOrderService salesOrderService;
    private final TransactionService transactionService;
    private final AuditService auditService;
    private final OrderNumberGenerator orderNumberGenerator;

    public InvoiceService(InvoiceRepository invoiceRepository, PaymentRepository paymentRepository,
                           CustomerService customerService, SalesOrderService salesOrderService,
                           TransactionService transactionService, AuditService auditService,
                           OrderNumberGenerator orderNumberGenerator) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.customerService = customerService;
        this.salesOrderService = salesOrderService;
        this.transactionService = transactionService;
        this.auditService = auditService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional(readOnly = true)
    public Page<Invoice> list(String search, InvoiceStatus status, UUID customerId, Pageable pageable) {
        Specification<Invoice> spec = Specification.allOf(
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                customerId == null ? null : (root, query, cb) -> cb.equal(root.get("customer").get("id"), customerId),
                (search == null || search.isBlank()) ? null : (root, query, cb) ->
                        cb.like(cb.lower(root.get("invoiceNumber")), "%" + search.toLowerCase() + "%")
        );
        Page<Invoice> page = invoiceRepository.findAll(spec, pageable);
        invoiceRepository.findAllWithItemsByIdIn(page.getContent().stream().map(Invoice::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public Invoice get(UUID id) {
        return invoiceRepository.findByIdWithItems(id).orElseThrow(() -> ApiException.notFound("Invoice not found"));
    }

    @Transactional(readOnly = true)
    public List<Payment> listPayments(UUID invoiceId) {
        get(invoiceId);
        return paymentRepository.findByInvoiceIdOrderByPaidAtAsc(invoiceId);
    }

    public Invoice create(UUID customerId, UUID salesOrderId, Instant dueDate, BigDecimal tax,
                           List<InvoiceItemRequest> itemRequests) {
        Customer customer = customerService.get(customerId);
        SalesOrder salesOrder = salesOrderId == null ? null : salesOrderService.get(salesOrderId);
        String invoiceNumber = orderNumberGenerator.generate("INV", invoiceRepository::countByInvoiceNumberStartingWith);

        Invoice invoice = new Invoice(invoiceNumber, salesOrder, customer, dueDate);
        invoice.replaceItems(salesOrder != null
                ? itemsFromSalesOrder(invoice, salesOrder, itemRequests)
                : itemsFromRequest(invoice, itemRequests));
        invoice.setTax(tax == null ? BigDecimal.ZERO : tax);

        Invoice saved = invoiceRepository.save(invoice);
        audit(saved.getId(), AuditAction.INVOICE_CREATED);
        return saved;
    }

    public Invoice issue(UUID id) {
        Invoice invoice = get(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw ApiException.conflict("Invoice must be draft to be issued (currently " + invoice.getStatus() + ")");
        }
        invoice.setIssueDate(Instant.now());
        if (invoice.getDueDate() == null) {
            invoice.setDueDate(Instant.now().plus(DEFAULT_DUE_DAYS, ChronoUnit.DAYS));
        }
        invoice.setStatus(InvoiceStatus.ISSUED);
        audit(id, AuditAction.INVOICE_ISSUED);
        return invoice;
    }

    public Payment recordPayment(UUID invoiceId, BigDecimal amount, PaymentMethod method, String reference) {
        Invoice invoice = get(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.ISSUED && invoice.getStatus() != InvoiceStatus.OVERDUE) {
            throw ApiException.conflict("Payments can only be recorded against an issued invoice (currently "
                    + invoice.getStatus() + ")");
        }
        BigDecimal alreadyPaid = paymentRepository.sumAmountByInvoiceId(invoiceId);
        BigDecimal newlyPaid = alreadyPaid.add(amount);
        if (newlyPaid.compareTo(invoice.getTotal()) > 0) {
            throw ApiException.badRequest("Payment would exceed the invoice's remaining balance of "
                    + invoice.getTotal().subtract(alreadyPaid));
        }
        Payment payment = paymentRepository.save(new Payment(invoiceId, amount, method, reference));
        if (newlyPaid.compareTo(invoice.getTotal()) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        }
        transactionService.record(TransactionType.INCOME, amount,
                "Payment for invoice " + invoice.getInvoiceNumber(), "INVOICE_PAYMENT", payment.getId(),
                payment.getPaidAt());
        audit(invoiceId, AuditAction.PAYMENT_RECORDED);
        return payment;
    }

    public Invoice markOverdue(UUID id) {
        Invoice invoice = get(id);
        if (invoice.getStatus() != InvoiceStatus.ISSUED) {
            throw ApiException.conflict("Only an issued invoice can be marked overdue (currently "
                    + invoice.getStatus() + ")");
        }
        if (invoice.getDueDate() == null || invoice.getDueDate().isAfter(Instant.now())) {
            throw ApiException.conflict("Invoice is not past its due date yet");
        }
        invoice.setStatus(InvoiceStatus.OVERDUE);
        return invoice;
    }

    public Invoice cancel(UUID id) {
        Invoice invoice = get(id);
        if (invoice.getStatus() != InvoiceStatus.DRAFT && invoice.getStatus() != InvoiceStatus.ISSUED
                && invoice.getStatus() != InvoiceStatus.OVERDUE) {
            throw ApiException.conflict("Invoice cannot be cancelled once it is " + invoice.getStatus());
        }
        if (paymentRepository.sumAmountByInvoiceId(id).signum() > 0) {
            throw ApiException.conflict("Cannot cancel an invoice that already has payments recorded against it");
        }
        invoice.setStatus(InvoiceStatus.CANCELLED);
        audit(id, AuditAction.INVOICE_CANCELLED);
        return invoice;
    }

    private List<InvoiceItem> itemsFromRequest(Invoice invoice, List<InvoiceItemRequest> itemRequests) {
        if (itemRequests == null || itemRequests.isEmpty()) {
            throw ApiException.badRequest("At least one invoice item is required when not generating from a sales order");
        }
        return itemRequests.stream()
                .map(r -> new InvoiceItem(invoice, r.description(), r.quantity(), r.unitPrice()))
                .toList();
    }

    private List<InvoiceItem> itemsFromSalesOrder(Invoice invoice, SalesOrder salesOrder,
                                                   List<InvoiceItemRequest> itemRequests) {
        if (itemRequests != null && !itemRequests.isEmpty()) {
            throw ApiException.badRequest("Items are copied automatically from the sales order and must not be provided");
        }
        return salesOrder.getItems().stream()
                .map(i -> new InvoiceItem(invoice, describeLine(i), i.getQuantity(), i.getUnitPrice()))
                .toList();
    }

    private String describeLine(SalesOrderItem item) {
        return item.getProduct().getSku() + " - " + item.getProduct().getName();
    }

    private void audit(UUID invoiceId, AuditAction action) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), action, "Invoice", invoiceId.toString(), null);
    }
}
