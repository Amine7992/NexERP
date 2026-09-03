package com.nexerp.hr.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.hr.domain.Department;
import com.nexerp.hr.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    public DepartmentService(DepartmentRepository departmentRepository, AuditService auditService) {
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Department> list() {
        return departmentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Department get(UUID id) {
        return departmentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Department not found"));
    }

    public Department create(String name, String description) {
        if (departmentRepository.existsByName(name)) {
            throw ApiException.conflict("A department named '" + name + "' already exists");
        }
        Department saved = departmentRepository.save(new Department(name, description));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.DEPARTMENT_CREATED, "Department",
                saved.getId().toString(), null);
        return saved;
    }

    public Department update(UUID id, String name, String description) {
        Department department = get(id);
        department.setName(name);
        department.setDescription(description);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.DEPARTMENT_UPDATED, "Department",
                id.toString(), null);
        return department;
    }
}
