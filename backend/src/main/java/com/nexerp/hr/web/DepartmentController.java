package com.nexerp.hr.web;

import com.nexerp.hr.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.view')")
    public List<DepartmentResponse> list() {
        return departmentService.list().stream().map(DepartmentResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.view')")
    public DepartmentResponse get(@PathVariable UUID id) {
        return DepartmentResponse.from(departmentService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('hr.create')")
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        DepartmentResponse response = DepartmentResponse.from(
                departmentService.create(request.name(), request.description()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.update')")
    public DepartmentResponse update(@PathVariable UUID id, @Valid @RequestBody DepartmentRequest request) {
        return DepartmentResponse.from(departmentService.update(id, request.name(), request.description()));
    }
}
