package com.nexerp.suppliers.repository;

import com.nexerp.suppliers.domain.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID>, JpaSpecificationExecutor<Supplier> {

    @Query("select s from Supplier s left join fetch s.addresses where s.id = :id")
    Optional<Supplier> findByIdWithAddresses(@Param("id") UUID id);

    @Query("select distinct s from Supplier s left join fetch s.addresses where s.id in :ids")
    List<Supplier> findAllWithAddressesByIdIn(@Param("ids") Collection<UUID> ids);
}
