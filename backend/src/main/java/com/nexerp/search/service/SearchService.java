package com.nexerp.search.service;

import com.nexerp.common.security.CurrentUser;
import com.nexerp.finance.service.InvoiceService;
import com.nexerp.hr.service.EmployeeService;
import com.nexerp.inventory.service.ProductService;
import com.nexerp.customers.service.CustomerService;
import com.nexerp.production.service.ProductionOrderService;
import com.nexerp.purchases.service.PurchaseOrderService;
import com.nexerp.sales.service.SalesOrderService;
import com.nexerp.search.web.SearchResultResponse;
import com.nexerp.suppliers.service.SupplierService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Fans a single query out across every module the caller can see, reusing
 * each module's own paginated list() search - the same code path its
 * dedicated screen uses, capped at a handful of results per category.
 * There's no single @PreAuthorize for this endpoint (results are
 * heterogeneous, mixed-permission): each category runs only if
 * CurrentUser actually holds that module's .view permission, so the
 * enforcement is exactly as strict as calling each module's own endpoint
 * directly would be - just assembled into one response for a command
 * palette / global search box.
 */
@Service
@Transactional(readOnly = true)
public class SearchService {

    private static final int RESULTS_PER_CATEGORY = 5;

    private final ProductService productService;
    private final CustomerService customerService;
    private final SupplierService supplierService;
    private final EmployeeService employeeService;
    private final SalesOrderService salesOrderService;
    private final PurchaseOrderService purchaseOrderService;
    private final ProductionOrderService productionOrderService;
    private final InvoiceService invoiceService;

    public SearchService(ProductService productService, CustomerService customerService,
                          SupplierService supplierService, EmployeeService employeeService,
                          SalesOrderService salesOrderService, PurchaseOrderService purchaseOrderService,
                          ProductionOrderService productionOrderService, InvoiceService invoiceService) {
        this.productService = productService;
        this.customerService = customerService;
        this.supplierService = supplierService;
        this.employeeService = employeeService;
        this.salesOrderService = salesOrderService;
        this.purchaseOrderService = purchaseOrderService;
        this.productionOrderService = productionOrderService;
        this.invoiceService = invoiceService;
    }

    public List<SearchResultResponse> search(String query) {
        List<SearchResultResponse> results = new ArrayList<>();
        if (query == null || query.isBlank()) {
            return results;
        }
        var page = PageRequest.of(0, RESULTS_PER_CATEGORY);

        if (CurrentUser.hasAuthority("inventory.view")) {
            productService.list(query, null, null, page).forEach(p -> results.add(new SearchResultResponse(
                    "PRODUCT", p.getId(), p.getSku() + " — " + p.getName(), "Product", "/products")));
        }
        if (CurrentUser.hasAuthority("sales.view")) {
            customerService.list(query, null, page).forEach(c -> results.add(new SearchResultResponse(
                    "CUSTOMER", c.getId(), c.getName(), "Customer", "/customers")));
            salesOrderService.list(query, null, null, page).forEach(o -> results.add(new SearchResultResponse(
                    "SALES_ORDER", o.getId(), o.getOrderNumber(), "Sales order · " + o.getCustomer().getName(),
                    "/sales-orders/" + o.getId())));
        }
        if (CurrentUser.hasAuthority("purchases.view")) {
            supplierService.list(query, null, page).forEach(s -> results.add(new SearchResultResponse(
                    "SUPPLIER", s.getId(), s.getName(), "Supplier", "/suppliers")));
            purchaseOrderService.list(query, null, null, page).forEach(o -> results.add(new SearchResultResponse(
                    "PURCHASE_ORDER", o.getId(), o.getOrderNumber(), "Purchase order · " + o.getSupplier().getName(),
                    "/purchase-orders/" + o.getId())));
        }
        if (CurrentUser.hasAuthority("production.view")) {
            productionOrderService.list(query, null, null, page).forEach(o -> results.add(new SearchResultResponse(
                    "PRODUCTION_ORDER", o.getId(), o.getOrderNumber(), "Production order · " + o.getProduct().getName(),
                    "/production-orders/" + o.getId())));
        }
        if (CurrentUser.hasAuthority("finance.view")) {
            invoiceService.list(query, null, null, page).forEach(i -> results.add(new SearchResultResponse(
                    "INVOICE", i.getId(), i.getInvoiceNumber(), "Invoice · " + i.getCustomer().getName(),
                    "/invoices/" + i.getId())));
        }
        if (CurrentUser.hasAuthority("hr.view")) {
            employeeService.list(query, null, null, null, page).forEach(e -> results.add(new SearchResultResponse(
                    "EMPLOYEE", e.getId(), e.getEmployeeNumber() + " — " + e.getFirstName() + " " + e.getLastName(),
                    "Employee", "/hr/employees")));
        }

        return results;
    }
}
