package com.nexerp.inventory.repository;

import com.nexerp.inventory.domain.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Inventory, UUID>, JpaSpecificationExecutor<Inventory> {

    @Query("select i from Inventory i where i.product.id = :productId and i.warehouse.id = :warehouseId")
    Optional<Inventory> findByProductIdAndWarehouseId(@Param("productId") UUID productId,
                                                        @Param("warehouseId") UUID warehouseId);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("select distinct i from Inventory i left join fetch i.product left join fetch i.warehouse where i.id in :ids")
    List<Inventory> findAllWithProductAndWarehouseByIdIn(@Param("ids") Collection<UUID> ids);

    @Query("""
            select i from Inventory i join i.product p
            where p.reorderPoint > 0 and (i.quantityOnHand - i.quantityReserved) <= p.reorderPoint
            """)
    List<Inventory> findLowStock();
}
