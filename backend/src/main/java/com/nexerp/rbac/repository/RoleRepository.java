package com.nexerp.rbac.repository;

import com.nexerp.rbac.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByName(String name);

    boolean existsByName(String name);

    // Fetch-joined so `permissions` is still readable after the transaction
    // closes (open-in-view is disabled) - see UserRepository for the same pattern.
    @Query("select distinct r from Role r left join fetch r.permissions")
    List<Role> findAllWithPermissions();

    @Query("select r from Role r left join fetch r.permissions where r.id = :id")
    Optional<Role> findByIdWithPermissions(@Param("id") UUID id);
}
