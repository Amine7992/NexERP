package com.nexerp.sales.repository;

import com.nexerp.sales.domain.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, UUID>, JpaSpecificationExecutor<SalesOrder> {

    long countByOrderNumberStartingWith(String prefix);

    @Query("""
            select distinct so from SalesOrder so
            left join fetch so.customer
            left join fetch so.warehouse
            left join fetch so.items i
            left join fetch i.product
            where so.id = :id
            """)
    Optional<SalesOrder> findByIdWithDetails(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("""
            select distinct so from SalesOrder so
            left join fetch so.customer
            left join fetch so.warehouse
            left join fetch so.items i
            left join fetch i.product
            where so.id in :ids
            """)
    List<SalesOrder> findAllWithDetailsByIdIn(@Param("ids") Collection<UUID> ids);
}
