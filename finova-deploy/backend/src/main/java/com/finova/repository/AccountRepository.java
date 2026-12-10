package com.finova.repository;

import com.finova.entity.Account;
import com.finova.enums.AccountStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long>, JpaSpecificationExecutor<Account> {
    Optional<Account> findByAccountNumber(String accountNumber);
    Optional<Account> findByUserId(Long userId);
    boolean existsByAccountNumber(String accountNumber);
    long countByStatus(AccountStatus status);

    // Id-only lookups so that account rows are first loaded by the locking queries below
    // (prevents stale balances from the persistence context).
    @Query("select a.id from Account a where a.accountNumber = :n")
    Optional<Long> findIdByAccountNumber(@Param("n") String accountNumber);

    @Query("select a.id from Account a where a.user.id = :u")
    Optional<Long> findIdByUserId(@Param("u") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id in :ids order by a.id")
    List<Account> lockAll(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.accountNumber = :n")
    Optional<Account> findForUpdate(@Param("n") String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.user.id = :u")
    Optional<Account> findForUpdateByUserId(@Param("u") Long userId);
}
