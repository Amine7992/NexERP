package com.nexerp.hr.web;

import com.nexerp.hr.domain.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ManualAttendanceRequest(
        @NotNull UUID employeeId,
        @NotNull LocalDate workDate,
        @NotNull AttendanceStatus status,
        Instant checkIn,
        Instant checkOut,
        @Size(max = 500) String notes
) {
}
