package com.nexerp.finance.domain;

import com.nexerp.common.entity.BaseEntity;
import com.nexerp.customers.domain.Customer;
import com.nexerp.sales.domain.SalesOrder;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Can optionally trace back to the sales order it was generated from, but
 * invoice_items are its own copy (not a live view of sales_order_items) so
 * a later change to the order never silently rewrites an already-issued
 * invoice. Payments are looked up separately by invoice id (PaymentRepository)
 * rather than mapped here, since payments are append-only financial records
 * that should never be touched by cascading an Invoice save.
 */
@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {

    @Column(name = "invoice_number", nullable = false, unique = true, length = 20)
    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sales_order_id")
    private SalesOrder salesOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    @Column(name = "issue_date")
    private Instant issueDate;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal tax = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("createdAt asc")
    private List<InvoiceItem> items = new ArrayList<>();

    protected Invoice() {
    }

    public Invoice(String invoiceNumber, SalesOrder salesOrder, Customer customer, Instant dueDate) {
        this.invoiceNumber = invoiceNumber;
        this.salesOrder = salesOrder;
        this.customer = customer;
        this.dueDate = dueDate;
    }

    public void replaceItems(List<InvoiceItem> newItems) {
        this.items.clear();
        this.items.addAll(newItems);
        this.subtotal = items.stream().map(InvoiceItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        recomputeTotal();
    }

    public void setTax(BigDecimal tax) {
        this.tax = tax == null ? BigDecimal.ZERO : tax;
        recomputeTotal();
    }

    private void recomputeTotal() {
        this.total = subtotal.add(tax);
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public SalesOrder getSalesOrder() {
        return salesOrder;
    }

    public Customer getCustomer() {
        return customer;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public Instant getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(Instant issueDate) {
        this.issueDate = issueDate;
    }

    public Instant getDueDate() {
        return dueDate;
    }

    public void setDueDate(Instant dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getTax() {
        return tax;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public List<InvoiceItem> getItems() {
        return items;
    }
}
