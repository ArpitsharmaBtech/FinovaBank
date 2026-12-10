package com.finova.repository;

import com.finova.entity.AccountApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountApplicationRepository extends JpaRepository<AccountApplication, Long> {
    Optional<AccountApplication> findTopByUserIdOrderByCreatedAtDesc(Long userId);
}
