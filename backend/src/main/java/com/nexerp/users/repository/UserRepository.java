package com.nexerp.users.repository;

import com.nexerp.users.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmailAndDeletedAtIsNull(String email);

    boolean existsByEmailAndDeletedAtIsNull(String email);

    @Query("select u from User u left join fetch u.roles where u.id = :id")
    Optional<User> findByIdWithRoles(@Param("id") UUID id);

    /**
     * Loaded for its side effect within the caller's transaction: since
     * these ids come from a persistence context that already holds the
     * matching User instances (e.g. from a prior Specification query), this
     * populates their `roles` collection in place via JPA's identity map, so
     * it stays readable after the transaction/session closes - a fetch-join
     * combined with Pageable would otherwise risk incorrect pagination.
     */
    @Query("select distinct u from User u left join fetch u.roles where u.id in :ids")
    List<User> findAllWithRolesByIdIn(@Param("ids") Collection<UUID> ids);
}
