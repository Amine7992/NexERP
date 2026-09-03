package com.nexerp.logistics.repository;

import com.nexerp.logistics.domain.Shipment;
import com.nexerp.logistics.domain.ShipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID>, JpaSpecificationExecutor<Shipment> {

    long countByShipmentNumberStartingWith(String prefix);

    boolean existsBySalesOrderIdAndStatusNot(UUID salesOrderId, ShipmentStatus status);

    @Query("""
            select distinct s from Shipment s
            left join fetch s.salesOrder
            left join fetch s.items i
            left join fetch i.product
            where s.id = :id
            """)
    Optional<Shipment> findByIdWithDetails(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("""
            select distinct s from Shipment s
            left join fetch s.salesOrder
            left join fetch s.items i
            left join fetch i.product
            where s.id in :ids
            """)
    List<Shipment> findAllWithDetailsByIdIn(@Param("ids") Collection<UUID> ids);
}
