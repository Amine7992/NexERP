package com.nexerp.finance.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.finance.domain.InvoiceStatus;
import com.nexerp.finance.service.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('finance.view')")
    public PageResponse<InvoiceResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) UUID customerId,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(invoiceService.list(search, status, customerId, pageable), InvoiceResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance.view')")
    public InvoiceResponse get(@PathVariable UUID id) {
        return InvoiceResponse.from(invoiceService.get(id));
    }

    @GetMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('finance.view')")
    public List<PaymentResponse> listPayments(@PathVariable UUID id) {
        return invoiceService.listPayments(id).stream().map(PaymentResponse::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('finance.create')")
    public ResponseEntity<InvoiceResponse> create(@Valid @RequestBody CreateInvoiceRequest request) {
        InvoiceResponse response = InvoiceResponse.from(invoiceService.create(
                request.customerId(), request.salesOrderId(), request.dueDate(), request.tax(), request.items()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAuthority('finance.create')")
    public InvoiceResponse issue(@PathVariable UUID id) {
        return InvoiceResponse.from(invoiceService.issue(id));
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('finance.create')")
    public ResponseEntity<PaymentResponse> recordPayment(@PathVariable UUID id, @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = PaymentResponse.from(
                invoiceService.recordPayment(id, request.amount(), request.method(), request.reference()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/mark-overdue")
    @PreAuthorize("hasAuthority('finance.create')")
    public InvoiceResponse markOverdue(@PathVariable UUID id) {
        return InvoiceResponse.from(invoiceService.markOverdue(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('finance.create')")
    public InvoiceResponse cancel(@PathVariable UUID id) {
        return InvoiceResponse.from(invoiceService.cancel(id));
    }
}
