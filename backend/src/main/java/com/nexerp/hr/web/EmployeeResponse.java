package com.nexerp.hr.web;

import com.nexerp.hr.domain.Employee;
import com.nexerp.hr.domain.EmployeeStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record EmployeeResponse(
        UUID id,
        String employeeNumber,
        String firstName,
        String lastName,
        String email,
        String phone,
        UUID departmentId,
        String departmentName,
        UUID positionId,
        String positionTitle,
        UUID userId,
        LocalDate hireDate,
        LocalDate terminationDate,
        EmployeeStatus status,
        Instant createdAt
) {
    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getEmployeeNumber(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getDepartment() == null ? null : employee.getDepartment().getId(),
                employee.getDepartment() == null ? null : employee.getDepartment().getName(),
                employee.getPosition() == null ? null : employee.getPosition().getId(),
                employee.getPosition() == null ? null : employee.getPosition().getTitle(),
                employee.getUserId(),
                employee.getHireDate(),
                employee.getTerminationDate(),
                employee.getStatus(),
                employee.getCreatedAt()
        );
    }
}
