package com.nexerp.hr.repository;

import com.nexerp.hr.domain.Position;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PositionRepository extends JpaRepository<Position, UUID> {

    @Query("select p from Position p left join fetch p.department where p.id = :id")
    Optional<Position> findByIdWithDepartment(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("select distinct p from Position p left join fetch p.department where p.id in :ids")
    List<Position> findAllWithDepartmentByIdIn(@Param("ids") Collection<UUID> ids);
}
