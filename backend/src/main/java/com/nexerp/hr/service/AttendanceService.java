package com.nexerp.hr.service;

import com.nexerp.audit.domain.AuditAction;
import com.nexerp.audit.service.AuditService;
import com.nexerp.common.exception.ApiException;
import com.nexerp.common.security.CurrentUser;
import com.nexerp.hr.domain.AttendanceRecord;
import com.nexerp.hr.domain.AttendanceStatus;
import com.nexerp.hr.domain.Employee;
import com.nexerp.hr.repository.AttendanceRecordRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * One attendance record per employee per day. Checking in creates it (or
 * reuses today's if an HR correction already exists); checking out fills
 * in the other half. HR staff can also write a record directly, for
 * absences/leave or corrections that don't go through check-in/check-out.
 */
@Service
@Transactional
public class AttendanceService {

    private final AttendanceRecordRepository attendanceRecordRepository;
    private final EmployeeService employeeService;
    private final AuditService auditService;

    public AttendanceService(AttendanceRecordRepository attendanceRecordRepository, EmployeeService employeeService,
                              AuditService auditService) {
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.employeeService = employeeService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<AttendanceRecord> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable) {
        Specification<AttendanceRecord> spec = Specification.allOf(
                employeeId == null ? null : (root, query, cb) -> cb.equal(root.get("employee").get("id"), employeeId),
                from == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("workDate"), from),
                to == null ? null : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("workDate"), to)
        );
        Page<AttendanceRecord> page = attendanceRecordRepository.findAll(spec, pageable);
        attendanceRecordRepository.findAllWithEmployeeByIdIn(page.getContent().stream().map(AttendanceRecord::getId).toList());
        return page;
    }

    public AttendanceRecord checkIn(UUID employeeId) {
        Employee employee = employeeService.get(employeeId);
        LocalDate today = LocalDate.now();
        AttendanceRecord record = attendanceRecordRepository.findByEmployeeIdAndWorkDate(employeeId, today)
                .orElseGet(() -> new AttendanceRecord(employee, today, AttendanceStatus.PRESENT, null, null, null));
        if (record.getCheckIn() != null) {
            throw ApiException.conflict("Already checked in today");
        }
        record.setStatus(AttendanceStatus.PRESENT);
        record.setCheckIn(Instant.now());
        AttendanceRecord saved = attendanceRecordRepository.save(record);
        audit(saved.getId());
        return saved;
    }

    public AttendanceRecord checkOut(UUID employeeId) {
        LocalDate today = LocalDate.now();
        AttendanceRecord record = attendanceRecordRepository.findByEmployeeIdAndWorkDate(employeeId, today)
                .filter(r -> r.getCheckIn() != null)
                .orElseThrow(() -> ApiException.conflict("You must check in before checking out"));
        if (record.getCheckOut() != null) {
            throw ApiException.conflict("Already checked out today");
        }
        record.setCheckOut(Instant.now());
        audit(record.getId());
        return record;
    }

    public AttendanceRecord recordManual(UUID employeeId, LocalDate workDate, AttendanceStatus status,
                                          Instant checkIn, Instant checkOut, String notes) {
        Employee employee = employeeService.get(employeeId);
        AttendanceRecord record = attendanceRecordRepository.findByEmployeeIdAndWorkDate(employeeId, workDate)
                .orElseGet(() -> new AttendanceRecord(employee, workDate, status, checkIn, checkOut, notes));
        record.setStatus(status);
        record.setCheckIn(checkIn);
        record.setCheckOut(checkOut);
        record.setNotes(notes);
        AttendanceRecord saved = attendanceRecordRepository.save(record);
        audit(saved.getId());
        return saved;
    }

    private void audit(UUID recordId) {
        auditService.recordSuccess(CurrentUser.id().orElse(null), AuditAction.ATTENDANCE_RECORDED,
                "AttendanceRecord", recordId.toString(), null);
    }
}
