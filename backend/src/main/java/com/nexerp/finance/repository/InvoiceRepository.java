package com.nexerp.finance.repository;

import com.nexerp.finance.domain.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {

    long countByInvoiceNumberStartingWith(String prefix);

    @Query("""
            select distinct i from Invoice i
            left join fetch i.customer
            left join fetch i.salesOrder
            left join fetch i.items
            where i.id = :id
            """)
    Optional<Invoice> findByIdWithItems(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("""
            select distinct i from Invoice i
            left join fetch i.customer
            left join fetch i.items
            where i.id in :ids
            """)
    List<Invoice> findAllWithItemsByIdIn(@Param("ids") Collection<UUID> ids);
}
