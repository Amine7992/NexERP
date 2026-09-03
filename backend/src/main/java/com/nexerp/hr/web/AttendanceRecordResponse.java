package com.nexerp.hr.web;

import com.nexerp.hr.domain.AttendanceRecord;
import com.nexerp.hr.domain.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AttendanceRecordResponse(
        UUID id,
        UUID employeeId,
        String employeeName,
        LocalDate workDate,
        AttendanceStatus status,
        Instant checkIn,
        Instant checkOut,
        String notes
) {
    public static AttendanceRecordResponse from(AttendanceRecord record) {
        return new AttendanceRecordResponse(
                record.getId(),
                record.getEmployee().getId(),
                record.getEmployee().getFirstName() + " " + record.getEmployee().getLastName(),
                record.getWorkDate(),
                record.getStatus(),
                record.getCheckIn(),
                record.getCheckOut(),
                record.getNotes()
        );
    }
}
