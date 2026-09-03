package com.nexerp.production.repository;

import com.nexerp.production.domain.ProductionOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, UUID>,
        JpaSpecificationExecutor<ProductionOrder> {

    long countByOrderNumberStartingWith(String prefix);

    @Query("""
            select distinct po from ProductionOrder po
            left join fetch po.product
            left join fetch po.warehouse
            left join fetch po.items i
            left join fetch i.component
            where po.id = :id
            """)
    Optional<ProductionOrder> findByIdWithDetails(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("""
            select distinct po from ProductionOrder po
            left join fetch po.product
            left join fetch po.warehouse
            left join fetch po.items i
            left join fetch i.component
            where po.id in :ids
            """)
    List<ProductionOrder> findAllWithDetailsByIdIn(@Param("ids") Collection<UUID> ids);
}
