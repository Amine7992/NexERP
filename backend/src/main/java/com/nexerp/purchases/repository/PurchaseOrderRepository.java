package com.nexerp.purchases.repository;

import com.nexerp.purchases.domain.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID>,
        JpaSpecificationExecutor<PurchaseOrder> {

    long countByOrderNumberStartingWith(String prefix);

    @Query("""
            select distinct po from PurchaseOrder po
            left join fetch po.supplier
            left join fetch po.warehouse
            left join fetch po.items i
            left join fetch i.product
            where po.id = :id
            """)
    Optional<PurchaseOrder> findByIdWithDetails(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("""
            select distinct po from PurchaseOrder po
            left join fetch po.supplier
            left join fetch po.warehouse
            left join fetch po.items i
            left join fetch i.product
            where po.id in :ids
            """)
    List<PurchaseOrder> findAllWithDetailsByIdIn(@Param("ids") Collection<UUID> ids);
}
