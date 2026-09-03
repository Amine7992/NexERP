package com.nexerp.hr.web;

import com.nexerp.hr.domain.Position;

import java.util.UUID;

public record PositionResponse(UUID id, String title, UUID departmentId, String departmentName, String description) {
    public static PositionResponse from(Position position) {
        return new PositionResponse(
                position.getId(),
                position.getTitle(),
                position.getDepartment() == null ? null : position.getDepartment().getId(),
                position.getDepartment() == null ? null : position.getDepartment().getName(),
                position.getDescription()
        );
    }
}
