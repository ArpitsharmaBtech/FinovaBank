package com.finova.service.impl;

import com.finova.dto.Responses.*;
import com.finova.entity.Account;
import com.finova.entity.AccountApplication;
import com.finova.entity.Transaction;
import com.finova.entity.User;
import com.finova.enums.*;
import com.finova.exception.BusinessException;
import com.finova.repository.AccountApplicationRepository;
import com.finova.repository.AccountRepository;
import com.finova.repository.TransactionRepository;
import com.finova.repository.UserRepository;
import com.finova.service.AuditService;
import com.finova.service.ManagerService;
import com.finova.service.NotificationService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ManagerServiceImpl implements ManagerService {
    private static final Map<String, String> SORTABLE = Map.of(
            "name", "user.fullName", "accountNumber", "accountNumber", "balance", "balance",
            "status", "status", "registered", "createdAt");

    private final UserRepository userRepo;
    private final AccountRepository accountRepo;
    private final AccountApplicationRepository applicationRepo;
    private final TransactionRepository txRepo;
    private final NotificationService notifications;
    private final AuditService audit;

    @Override
    @Transactional(readOnly = true)
    public ManagerDashboardDto dashboard() {
        long deposits = txRepo.countByType(TransactionType.DEPOSIT);
        long withdrawals = txRepo.countByType(TransactionType.WITHDRAWAL);
        long transfers = txRepo.countByType(TransactionType.TRANSFER_SENT);
        return new ManagerDashboardDto(userRepo.countByRole(Role.CUSTOMER),
                accountRepo.countByStatus(AccountStatus.ACTIVE), accountRepo.countByStatus(AccountStatus.PENDING),
                accountRepo.countByStatus(AccountStatus.BLOCKED), accountRepo.countByStatus(AccountStatus.REJECTED),
                nz(txRepo.sumByType(TransactionType.DEPOSIT)), nz(txRepo.sumByType(TransactionType.WITHDRAWAL)),
                nz(txRepo.sumByType(TransactionType.TRANSFER_SENT)), deposits + withdrawals + transfers);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerSummaryDto> customers(String search, AccountStatus status, int page, int size, String sortBy, String direction) {
        Specification<Account> spec = (root, q, cb) -> {
            Join<Account, User> u = root.join("user");
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(u.get("role"), Role.CUSTOMER));
            if (status != null) ps.add(cb.equal(root.get("status"), status));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase().replace("%", "").replace("_", "") + "%";
                ps.add(cb.or(cb.like(cb.lower(u.get("fullName")), like), cb.like(cb.lower(u.get("email")), like),
                        cb.like(root.get("accountNumber"), like)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        String prop = SORTABLE.getOrDefault(sortBy == null ? "registered" : sortBy, "createdAt");
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Page<Account> p = accountRepo.findAll(spec, PageRequest.of(page, size, Sort.by(dir, prop).and(Sort.by(Sort.Direction.DESC, "id"))));
        return PageResponse.of(p.map(this::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDetailDto customerByAccountNumber(String accountNumber) {
        Account a = accountRepo.findByAccountNumber(accountNumber).filter(x -> x.getUser().getRole() == Role.CUSTOMER)
                .orElseThrow(() -> BusinessException.notFound("Customer account not found"));
        return toDetail(a);
    }

    @Override
    @Transactional
    public CustomerDetailDto approve(Long userId, Long managerId) {
        Account a = lockCustomerAccount(userId);
        requireStatus(a, AccountStatus.PENDING);
        a.setStatus(AccountStatus.ACTIVE);
        review(userId, managerId, ApplicationStatus.APPROVED, null);
        notifications.notifyUser(userId, NotificationType.ACCOUNT_APPROVED, "Account approved",
                "Congratulations! Your account " + a.getAccountNumber() + " has been approved. You can now log in.", true);
        audit.log(managerId, "ACCOUNT_APPROVE", "ACCOUNT", a.getAccountNumber(), null);
        return toDetail(a);
    }

    @Override
    @Transactional
    public CustomerDetailDto reject(Long userId, Long managerId, String reason) {
        Account a = lockCustomerAccount(userId);
        requireStatus(a, AccountStatus.PENDING);
        a.setStatus(AccountStatus.REJECTED);
        String r = reason == null || reason.isBlank() ? null : reason.trim();
        review(userId, managerId, ApplicationStatus.REJECTED, r);
        notifications.notifyUser(userId, NotificationType.ACCOUNT_REJECTED, "Account application rejected",
                "Your account application was rejected." + (r == null ? "" : " Reason: " + r), true);
        audit.log(managerId, "ACCOUNT_REJECT", "ACCOUNT", a.getAccountNumber(), r);
        return toDetail(a);
    }

    @Override
    @Transactional
    public CustomerDetailDto block(Long userId, Long managerId) {
        Account a = lockCustomerAccount(userId);
        requireStatus(a, AccountStatus.ACTIVE);
        a.setStatus(AccountStatus.BLOCKED);
        notifications.notifyUser(userId, NotificationType.ACCOUNT_BLOCKED, "Account blocked",
                "Your account " + a.getAccountNumber() + " has been blocked. Please contact the bank.", true);
        audit.log(managerId, "ACCOUNT_BLOCK", "ACCOUNT", a.getAccountNumber(), null);
        return toDetail(a);
    }

    @Override
    @Transactional
    public CustomerDetailDto unblock(Long userId, Long managerId) {
        Account a = lockCustomerAccount(userId);
        requireStatus(a, AccountStatus.BLOCKED);
        a.setStatus(AccountStatus.ACTIVE);
        notifications.notifyUser(userId, NotificationType.ACCOUNT_UNBLOCKED, "Account unblocked",
                "Your account " + a.getAccountNumber() + " has been unblocked and is active again.", true);
        audit.log(managerId, "ACCOUNT_UNBLOCK", "ACCOUNT", a.getAccountNumber(), null);
        return toDetail(a);
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsDto analytics() {
        List<TypeStat> byType = new ArrayList<>();
        for (TransactionType t : List.of(TransactionType.DEPOSIT, TransactionType.WITHDRAWAL, TransactionType.TRANSFER_SENT)) {
            byType.add(new TypeStat(t.name(), txRepo.countByType(t), nz(txRepo.sumByType(t))));
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(13);
        Map<LocalDate, BigDecimal[]> buckets = new TreeMap<>();
        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            buckets.put(d, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Transaction t : txRepo.findByCreatedAtGreaterThanEqual(start.atStartOfDay())) {
            BigDecimal[] b = buckets.get(t.getCreatedAt().toLocalDate());
            if (b == null) continue;
            switch (t.getType()) {
                case DEPOSIT -> b[0] = b[0].add(t.getAmount());
                case WITHDRAWAL -> b[1] = b[1].add(t.getAmount());
                case TRANSFER_SENT -> b[2] = b[2].add(t.getAmount());
                default -> { }
            }
        }
        List<DailyStat> daily = buckets.entrySet().stream()
                .map(e -> new DailyStat(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2])).toList();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AccountStatus s : AccountStatus.values()) byStatus.put(s.name(), accountRepo.countByStatus(s));
        return new AnalyticsDto(byType, daily, byStatus);
    }

    // ------------------------------------------------------------------ helpers

    private Account lockCustomerAccount(Long userId) {
        Account a = accountRepo.findForUpdateByUserId(userId).orElseThrow(() -> BusinessException.notFound("Customer not found"));
        if (a.getUser().getRole() != Role.CUSTOMER) throw BusinessException.notFound("Customer not found");
        return a;
    }

    private void requireStatus(Account a, AccountStatus expected) {
        if (a.getStatus() != expected) {
            throw new BusinessException(HttpStatus.CONFLICT, "Action not allowed: account is " + a.getStatus() + ", expected " + expected);
        }
    }

    private void review(Long userId, Long managerId, ApplicationStatus status, String reason) {
        applicationRepo.findTopByUserIdOrderByCreatedAtDesc(userId).ifPresent(app -> {
            app.setApplicationStatus(status); app.setReviewedBy(managerId); app.setReviewedAt(LocalDateTime.now()); app.setRejectionReason(reason);
        });
    }

    private CustomerSummaryDto toSummary(Account a) {
        User u = a.getUser();
        return new CustomerSummaryDto(u.getId(), a.getId(), u.getFullName(), a.getAccountNumber(), u.getEmail(),
                a.getStatus(), a.getBalance(), u.getCreatedAt());
    }

    private CustomerDetailDto toDetail(Account a) {
        User u = a.getUser();
        Optional<AccountApplication> app = applicationRepo.findTopByUserIdOrderByCreatedAtDesc(u.getId());
        return new CustomerDetailDto(u.getId(), a.getId(), u.getFullName(), a.getAccountNumber(), u.getEmail(),
                a.getStatus(), a.getBalance(), u.getCreatedAt(), u.getDateOfBirth(), u.getGender(), u.getAddress(), u.getCity(),
                u.getState(), u.getPinCode(), a.getAccountType(), app.map(x -> x.getApplicationStatus().name()).orElse(null),
                app.map(AccountApplication::getRejectionReason).orElse(null), app.map(AccountApplication::getReviewedAt).orElse(null));
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO.setScale(2) : v; }
}
