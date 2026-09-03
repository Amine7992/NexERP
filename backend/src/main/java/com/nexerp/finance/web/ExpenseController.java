package com.nexerp.finance.web;

import com.nexerp.common.web.PageResponse;
import com.nexerp.finance.domain.ExpenseCategory;
import com.nexerp.finance.domain.ExpenseStatus;
import com.nexerp.finance.service.ExpenseService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('finance.view')")
    public PageResponse<ExpenseResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ExpenseCategory category,
            @RequestParam(required = false) ExpenseStatus status,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(expenseService.list(search, category, status, pageable), ExpenseResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance.view')")
    public ExpenseResponse get(@PathVariable UUID id) {
        return ExpenseResponse.from(expenseService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('finance.create')")
    public ResponseEntity<ExpenseResponse> create(@Valid @RequestBody ExpenseRequest request) {
        ExpenseResponse response = ExpenseResponse.from(expenseService.create(request.category(),
                request.description(), request.amount(), request.expenseDate(), request.notes()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('finance.create')")
    public ExpenseResponse update(@PathVariable UUID id, @Valid @RequestBody ExpenseRequest request) {
        return ExpenseResponse.from(expenseService.update(id, request.category(), request.description(),
                request.amount(), request.expenseDate(), request.notes()));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('finance.create')")
    public ExpenseResponse submit(@PathVariable UUID id) {
        return ExpenseResponse.from(expenseService.submit(id));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('finance.create')")
    public ExpenseResponse approve(@PathVariable UUID id) {
        return ExpenseResponse.from(expenseService.approve(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('finance.create')")
    public ExpenseResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectExpenseRequest request) {
        return ExpenseResponse.from(expenseService.reject(id, request.reason()));
    }

    @PostMapping("/{id}/mark-paid")
    @PreAuthorize("hasAuthority('finance.create')")
    public ExpenseResponse markPaid(@PathVariable UUID id) {
        return ExpenseResponse.from(expenseService.markPaid(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('finance.create')")
    public ExpenseResponse cancel(@PathVariable UUID id) {
        return ExpenseResponse.from(expenseService.cancel(id));
    }
}
