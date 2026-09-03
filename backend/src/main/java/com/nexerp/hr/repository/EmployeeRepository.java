package com.nexerp.hr.repository;

import com.nexerp.hr.domain.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {

    long countByEmployeeNumberStartingWith(String prefix);

    @Query("select e from Employee e left join fetch e.department left join fetch e.position where e.id = :id")
    Optional<Employee> findByIdWithDetails(@Param("id") UUID id);

    @Query("select e from Employee e left join fetch e.department left join fetch e.position where e.userId = :userId")
    Optional<Employee> findByUserIdWithDetails(@Param("userId") UUID userId);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("select distinct e from Employee e left join fetch e.department left join fetch e.position where e.id in :ids")
    List<Employee> findAllWithDetailsByIdIn(@Param("ids") Collection<UUID> ids);
}
