package com.finova.repository;

import com.finova.entity.Transaction;
import com.finova.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {
    Optional<Transaction> findByTransactionReferenceAndType(String reference, TransactionType type);
    long countByType(TransactionType type);
    List<Transaction> findByCreatedAtGreaterThanEqual(LocalDateTime from);

    @Query("select sum(t.amount) from Transaction t where t.type = :type")
    BigDecimal sumByType(@Param("type") TransactionType type);

    @Query("select sum(t.amount) from Transaction t where t.type = :type and t.receiver.id = :accountId")
    BigDecimal sumReceived(@Param("type") TransactionType type, @Param("accountId") Long accountId);

    @Query("select sum(t.amount) from Transaction t where t.type = :type and t.sender.id = :accountId")
    BigDecimal sumSent(@Param("type") TransactionType type, @Param("accountId") Long accountId);
}
