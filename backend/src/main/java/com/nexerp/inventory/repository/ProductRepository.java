package com.nexerp.inventory.repository;

import com.nexerp.inventory.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    boolean existsBySkuAndDeletedAtIsNull(String sku);

    @Query("select p from Product p left join fetch p.category where p.id = :id")
    Optional<Product> findByIdWithCategory(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this batch fetch-join
    // exists: populates `category` on already-managed entities from a prior
    // Specification query, in place, via JPA's identity map.
    @Query("select distinct p from Product p left join fetch p.category where p.id in :ids")
    List<Product> findAllWithCategoryByIdIn(@Param("ids") Collection<UUID> ids);
}
