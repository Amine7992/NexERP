package com.nexerp.inventory.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.inventory.domain.Warehouse;
import com.nexerp.inventory.repository.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final AuditService auditService;

    public WarehouseService(WarehouseRepository warehouseRepository, AuditService auditService) {
        this.warehouseRepository = warehouseRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Warehouse> list() {
        return warehouseRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Warehouse get(UUID id) {
        return warehouseRepository.findById(id).orElseThrow(() -> ApiException.notFound("Warehouse not found"));
    }

    public Warehouse create(String name, String code, String address) {
        if (warehouseRepository.existsByCode(code)) {
            throw ApiException.conflict("A warehouse with code '" + code + "' already exists");
        }
        Warehouse saved = warehouseRepository.save(new Warehouse(name, code, address));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.WAREHOUSE_CREATED, "Warehouse",
                saved.getId().toString(), null);
        return saved;
    }

    public Warehouse update(UUID id, String name, String address, boolean active) {
        Warehouse warehouse = get(id);
        warehouse.setName(name);
        warehouse.setAddress(address);
        warehouse.setActive(active);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.WAREHOUSE_UPDATED, "Warehouse",
                id.toString(), null);
        return warehouse;
    }
}
