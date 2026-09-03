package com.nexerp.hr.repository;

import com.nexerp.hr.domain.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID>,
        JpaSpecificationExecutor<AttendanceRecord> {

    @Query("select a from AttendanceRecord a where a.employee.id = :employeeId and a.workDate = :workDate")
    Optional<AttendanceRecord> findByEmployeeIdAndWorkDate(@Param("employeeId") UUID employeeId,
                                                            @Param("workDate") LocalDate workDate);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("select distinct a from AttendanceRecord a left join fetch a.employee where a.id in :ids")
    List<AttendanceRecord> findAllWithEmployeeByIdIn(@Param("ids") Collection<UUID> ids);
}
