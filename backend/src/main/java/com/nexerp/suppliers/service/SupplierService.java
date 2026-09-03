package com.nexerp.suppliers.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.suppliers.domain.Supplier;
import com.nexerp.suppliers.domain.SupplierAddress;
import com.nexerp.suppliers.domain.SupplierStatus;
import com.nexerp.suppliers.repository.SupplierRepository;
import com.nexerp.suppliers.web.SupplierAddressRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SupplierService {

    private static final Specification<Supplier> NOT_DELETED =
            (root, query, cb) -> cb.isNull(root.get("deletedAt"));

    private final SupplierRepository supplierRepository;
    private final AuditService auditService;

    public SupplierService(SupplierRepository supplierRepository, AuditService auditService) {
        this.supplierRepository = supplierRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Supplier> list(String search, SupplierStatus status, Pageable pageable) {
        Specification<Supplier> spec = Specification.allOf(
                NOT_DELETED,
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                (search == null || search.isBlank()) ? null : (root, query, cb) ->
                        cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%")
        );
        Page<Supplier> page = supplierRepository.findAll(spec, pageable);
        supplierRepository.findAllWithAddressesByIdIn(page.getContent().stream().map(Supplier::getId).toList());
        return page;
    }

    @Transactional(readOnly = true)
    public Supplier get(UUID id) {
        return supplierRepository.findByIdWithAddresses(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> ApiException.notFound("Supplier not found"));
    }

    public Supplier create(String name, String email, String phone, List<SupplierAddressRequest> addresses) {
        Supplier supplier = new Supplier(name, email, phone);
        supplier.replaceAddresses(toEntities(supplier, addresses));
        Supplier saved = supplierRepository.save(supplier);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.SUPPLIER_CREATED, "Supplier",
                saved.getId().toString(), null);
        return saved;
    }

    public Supplier update(UUID id, String name, String email, String phone, SupplierStatus status,
                            List<SupplierAddressRequest> addresses) {
        Supplier supplier = get(id);
        supplier.setName(name);
        supplier.setEmail(email);
        supplier.setPhone(phone);
        supplier.setStatus(status);
        supplier.replaceAddresses(toEntities(supplier, addresses));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.SUPPLIER_UPDATED, "Supplier",
                id.toString(), null);
        return supplier;
    }

    public void delete(UUID id) {
        Supplier supplier = get(id);
        supplier.markDeleted();
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.SUPPLIER_DELETED, "Supplier",
                id.toString(), null);
    }

    private List<SupplierAddress> toEntities(Supplier supplier, List<SupplierAddressRequest> addresses) {
        return addresses.stream()
                .map(a -> new SupplierAddress(supplier, a.line1(), a.line2(), a.city(), a.state(), a.postalCode(),
                        a.country(), a.isDefault()))
                .toList();
    }
}
