package com.nexerp.customers.repository;

import com.nexerp.customers.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {

    @Query("select c from Customer c left join fetch c.addresses where c.id = :id")
    Optional<Customer> findByIdWithAddresses(@Param("id") UUID id);

    // See UserRepository.findAllWithRolesByIdIn for why this pattern exists.
    @Query("select distinct c from Customer c left join fetch c.addresses where c.id in :ids")
    List<Customer> findAllWithAddressesByIdIn(@Param("ids") Collection<UUID> ids);
}
