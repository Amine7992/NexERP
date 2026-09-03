package com.nexerp.hr.web;

import com.nexerp.hr.service.PositionService;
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
@RequestMapping("/api/v1/positions")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.view')")
    public List<PositionResponse> list() {
        return positionService.list().stream().map(PositionResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.view')")
    public PositionResponse get(@PathVariable UUID id) {
        return PositionResponse.from(positionService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('hr.create')")
    public ResponseEntity<PositionResponse> create(@Valid @RequestBody PositionRequest request) {
        PositionResponse response = PositionResponse.from(
                positionService.create(request.title(), request.departmentId(), request.description()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.update')")
    public PositionResponse update(@PathVariable UUID id, @Valid @RequestBody PositionRequest request) {
        return PositionResponse.from(
                positionService.update(id, request.title(), request.departmentId(), request.description()));
    }
}
