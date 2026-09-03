package com.nexerp.hr.web;

import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.common.web.PageResponse;
import com.nexerp.hr.domain.Employee;
import com.nexerp.hr.service.AttendanceService;
import com.nexerp.hr.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hr/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final EmployeeService employeeService;

    public AttendanceController(AttendanceService attendanceService, EmployeeService employeeService) {
        this.attendanceService = attendanceService;
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.view')")
    public PageResponse<AttendanceRecordResponse> list(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 25, sort = "workDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(attendanceService.list(employeeId, from, to, pageable), AttendanceRecordResponse::from);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('hr.update')")
    public AttendanceRecordResponse record(@Valid @RequestBody ManualAttendanceRequest request) {
        return AttendanceRecordResponse.from(attendanceService.recordManual(request.employeeId(), request.workDate(),
                request.status(), request.checkIn(), request.checkOut(), request.notes()));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('hr.self.view')")
    public PageResponse<AttendanceRecordResponse> myAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 25, sort = "workDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Employee employee = employeeService.getByUserId(currentUserId());
        return PageResponse.of(attendanceService.list(employee.getId(), from, to, pageable), AttendanceRecordResponse::from);
    }

    @PostMapping("/me/check-in")
    @PreAuthorize("hasAuthority('hr.self.checkin')")
    public ResponseEntity<AttendanceRecordResponse> checkIn() {
        Employee employee = employeeService.getByUserId(currentUserId());
        AttendanceRecordResponse response = AttendanceRecordResponse.from(attendanceService.checkIn(employee.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/me/check-out")
    @PreAuthorize("hasAuthority('hr.self.checkin')")
    public AttendanceRecordResponse checkOut() {
        Employee employee = employeeService.getByUserId(currentUserId());
        return AttendanceRecordResponse.from(attendanceService.checkOut(employee.getId()));
    }

    private UUID currentUserId() {
        return CurrentUser.id().orElseThrow(() -> ApiException.unauthorized("Authentication required"));
    }
}
