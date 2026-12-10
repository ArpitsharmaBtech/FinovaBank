package com.finova.repository;

import com.finova.entity.TransactionIdempotency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransactionIdempotencyRepository extends JpaRepository<TransactionIdempotency, Long> {
    Optional<TransactionIdempotency> findByIdempotencyKey(String key);
}
