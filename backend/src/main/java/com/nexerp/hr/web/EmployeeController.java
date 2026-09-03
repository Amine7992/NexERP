package com.nexerp.hr.web;

import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.common.web.PageResponse;
import com.nexerp.hr.domain.EmployeeStatus;
import com.nexerp.hr.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.view')")
    public PageResponse<EmployeeResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID positionId,
            @RequestParam(required = false) EmployeeStatus status,
            @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(employeeService.list(search, departmentId, positionId, status, pageable),
                EmployeeResponse::from);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('hr.self.view')")
    public EmployeeResponse me() {
        UUID userId = CurrentUser.id().orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        return EmployeeResponse.from(employeeService.getByUserId(userId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.view')")
    public EmployeeResponse get(@PathVariable UUID id) {
        return EmployeeResponse.from(employeeService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('hr.create')")
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse response = EmployeeResponse.from(employeeService.create(request.firstName(),
                request.lastName(), request.email(), request.phone(), request.departmentId(), request.positionId(),
                request.hireDate()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.update')")
    public EmployeeResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return EmployeeResponse.from(employeeService.update(id, request.firstName(), request.lastName(),
                request.email(), request.phone(), request.departmentId(), request.positionId(), request.status(),
                request.terminationDate()));
    }

    @PostMapping("/{id}/assign-user")
    @PreAuthorize("hasAuthority('hr.update')")
    public EmployeeResponse assignUser(@PathVariable UUID id, @Valid @RequestBody AssignUserRequest request) {
        return EmployeeResponse.from(employeeService.assignUser(id, request.userId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.update')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
