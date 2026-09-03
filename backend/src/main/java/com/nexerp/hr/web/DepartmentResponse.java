package com.nexerp.hr.web;

import com.nexerp.hr.domain.Department;

import java.util.UUID;

public record DepartmentResponse(UUID id, String name, String description) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(), department.getDescription());
    }
}
