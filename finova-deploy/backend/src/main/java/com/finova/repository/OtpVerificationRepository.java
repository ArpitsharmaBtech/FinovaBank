package com.finova.repository;

import com.finova.entity.OtpVerification;
import com.finova.enums.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(String email, OtpPurpose purpose);

    /** Runs in its own transaction so failed attempts are persisted even when the caller rolls back. */
    @Modifying
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Query("update OtpVerification o set o.attempts = o.attempts + 1 where o.id = :id")
    int incrementAttempts(@Param("id") Long id);
}
