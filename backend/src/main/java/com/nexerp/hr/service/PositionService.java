package com.nexerp.hr.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.hr.domain.Department;
import com.nexerp.hr.domain.Position;
import com.nexerp.hr.repository.PositionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class PositionService {

    private final PositionRepository positionRepository;
    private final DepartmentService departmentService;
    private final AuditService auditService;

    public PositionService(PositionRepository positionRepository, DepartmentService departmentService,
                            AuditService auditService) {
        this.positionRepository = positionRepository;
        this.departmentService = departmentService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Position> list() {
        List<Position> positions = positionRepository.findAll();
        positionRepository.findAllWithDepartmentByIdIn(positions.stream().map(Position::getId).toList());
        return positions;
    }

    @Transactional(readOnly = true)
    public Position get(UUID id) {
        return positionRepository.findByIdWithDepartment(id)
                .orElseThrow(() -> ApiException.notFound("Position not found"));
    }

    public Position create(String title, UUID departmentId, String description) {
        Department department = departmentId == null ? null : departmentService.get(departmentId);
        Position saved = positionRepository.save(new Position(title, department, description));
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.POSITION_CREATED, "Position",
                saved.getId().toString(), null);
        return saved;
    }

    public Position update(UUID id, String title, UUID departmentId, String description) {
        Position position = get(id);
        position.setTitle(title);
        position.setDepartment(departmentId == null ? null : departmentService.get(departmentId));
        position.setDescription(description);
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.POSITION_UPDATED, "Position",
                id.toString(), null);
        return position;
    }
}
