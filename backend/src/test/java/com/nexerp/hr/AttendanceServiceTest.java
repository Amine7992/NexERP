package com.nexerp.hr;

import com.nexerp.common.exception.ApiException;
import com.nexerp.hr.domain.AttendanceRecord;
import com.nexerp.hr.domain.AttendanceStatus;
import com.nexerp.hr.service.AttendanceService;
import com.nexerp.hr.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the check-in/check-out state machine and the manual-entry
 * upsert HR staff use for absences and corrections - this is the module
 * where a missing "already checked in" guard would let attendance data
 * silently overwrite itself.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AttendanceServiceTest {

    @Autowired
    private AttendanceService attendanceService;
    @Autowired
    private EmployeeService employeeService;

    private UUID employeeId;

    @BeforeEach
    void seed() {
        employeeId = employeeService.create("Ada", "Lovelace", "ada-" + UUID.randomUUID() + "@example.com", null,
                null, null, LocalDate.of(2024, 1, 15)).getId();
    }

    @Test
    void checkIn_createsTodaysRecordAsPresent() {
        AttendanceRecord record = attendanceService.checkIn(employeeId);

        assertThat(record.getWorkDate()).isEqualTo(LocalDate.now());
        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(record.getCheckIn()).isNotNull();
        assertThat(record.getCheckOut()).isNull();
    }

    @Test
    void checkIn_twiceSameDay_isRejected() {
        attendanceService.checkIn(employeeId);

        assertThatThrownBy(() -> attendanceService.checkIn(employeeId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Already checked in");
    }

    @Test
    void checkOut_withoutCheckIn_isRejected() {
        assertThatThrownBy(() -> attendanceService.checkOut(employeeId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must check in");
    }

    @Test
    void checkIn_thenCheckOut_recordsBothTimestamps() {
        attendanceService.checkIn(employeeId);

        AttendanceRecord record = attendanceService.checkOut(employeeId);

        assertThat(record.getCheckIn()).isNotNull();
        assertThat(record.getCheckOut()).isNotNull();
    }

    @Test
    void checkOut_twiceSameDay_isRejected() {
        attendanceService.checkIn(employeeId);
        attendanceService.checkOut(employeeId);

        assertThatThrownBy(() -> attendanceService.checkOut(employeeId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Already checked out");
    }

    @Test
    void recordManual_forAbsence_createsRecordWithoutCheckTimes() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        AttendanceRecord record = attendanceService.recordManual(employeeId, yesterday, AttendanceStatus.ABSENT,
                null, null, "Sick day");

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(record.getCheckIn()).isNull();
        assertThat(record.getNotes()).isEqualTo("Sick day");
    }

    @Test
    void recordManual_correctsExistingRecord() {
        attendanceService.checkIn(employeeId);
        LocalDate today = LocalDate.now();

        AttendanceRecord corrected = attendanceService.recordManual(employeeId, today, AttendanceStatus.HALF_DAY,
                Instant.now(), Instant.now(), "Left early");

        assertThat(corrected.getStatus()).isEqualTo(AttendanceStatus.HALF_DAY);
        assertThat(corrected.getNotes()).isEqualTo("Left early");
    }
}
