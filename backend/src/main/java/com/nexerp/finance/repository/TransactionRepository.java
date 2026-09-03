package com.nexerp.finance.repository;

import com.nexerp.finance.domain.Transaction;
import com.nexerp.finance.domain.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.type = :type and t.occurredAt between :from and :to
            """)
    BigDecimal sumByTypeAndOccurredAtBetween(@Param("type") TransactionType type, @Param("from") Instant from,
                                              @Param("to") Instant to);
}
