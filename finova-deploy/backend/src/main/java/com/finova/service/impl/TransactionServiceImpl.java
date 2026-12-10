package com.finova.service.impl;

import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;
import com.finova.entity.Account;
import com.finova.entity.Transaction;
import com.finova.entity.TransactionIdempotency;
import com.finova.entity.User;
import com.finova.enums.AccountStatus;
import com.finova.enums.NotificationType;
import com.finova.enums.TransactionStatus;
import com.finova.enums.TransactionType;
import com.finova.exception.BusinessException;
import com.finova.repository.AccountRepository;
import com.finova.repository.TransactionIdempotencyRepository;
import com.finova.repository.TransactionRepository;
import com.finova.repository.UserRepository;
import com.finova.service.AuditService;
import com.finova.service.NotificationService;
import com.finova.service.TransactionService;
import com.finova.util.Formats;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {
    static final BigDecimal MAX_CASH = new BigDecimal("10000000.00");
    static final BigDecimal MAX_TRANSFER = new BigDecimal("1000000.00");
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final AccountRepository accountRepo;
    private final TransactionRepository txRepo;
    private final TransactionIdempotencyRepository idemRepo;
    private final UserRepository userRepo;
    private final NotificationService notifications;
    private final AuditService audit;
    private final PasswordEncoder passwordEncoder;

    // ------------------------------------------------------------------ deposit / withdraw

    @Override
    @Transactional
    public TransactionDto deposit(MoneyRequest req, Long performedBy) {
        BigDecimal amount = validAmount(req.amount(), MAX_CASH);
        Account acc = accountRepo.findForUpdate(req.accountNumber().trim()).orElseThrow(() -> BusinessException.notFound("Account not found"));
        if (acc.getStatus() != AccountStatus.ACTIVE) throw BusinessException.badRequest("Deposits are allowed only on ACTIVE accounts");
        acc.setBalance(acc.getBalance().add(amount));
        Transaction tx = txRepo.save(Transaction.builder().transactionReference(Formats.newReference()).type(TransactionType.DEPOSIT)
                .receiver(acc).amount(amount).description(clean(req.description(), "Cash deposit")).status(TransactionStatus.COMPLETED).build());
        notifications.notifyUser(acc.getUser().getId(), NotificationType.DEPOSIT, "Deposit successful",
                Formats.money(amount) + " was deposited to account " + Formats.maskAccount(acc.getAccountNumber()) + ". Ref: " + tx.getTransactionReference(), true);
        audit.log(performedBy, "DEPOSIT", "TRANSACTION", tx.getTransactionReference(), Formats.money(amount) + " to " + acc.getAccountNumber());
        return toDto(tx);
    }

    @Override
    @Transactional
    public TransactionDto withdraw(MoneyRequest req, Long performedBy) {
        BigDecimal amount = validAmount(req.amount(), MAX_CASH);
        Account acc = accountRepo.findForUpdate(req.accountNumber().trim()).orElseThrow(() -> BusinessException.notFound("Account not found"));
        if (acc.getStatus() != AccountStatus.ACTIVE) throw BusinessException.badRequest("Withdrawals are allowed only on ACTIVE accounts");
        if (acc.getBalance().compareTo(amount) < 0) throw BusinessException.badRequest("Insufficient balance");
        acc.setBalance(acc.getBalance().subtract(amount));
        Transaction tx = txRepo.save(Transaction.builder().transactionReference(Formats.newReference()).type(TransactionType.WITHDRAWAL)
                .sender(acc).amount(amount).description(clean(req.description(), "Cash withdrawal")).status(TransactionStatus.COMPLETED).build());
        notifications.notifyUser(acc.getUser().getId(), NotificationType.WITHDRAWAL, "Withdrawal successful",
                Formats.money(amount) + " was withdrawn from account " + Formats.maskAccount(acc.getAccountNumber()) + ". Ref: " + tx.getTransactionReference(), true);
        audit.log(performedBy, "WITHDRAWAL", "TRANSACTION", tx.getTransactionReference(), Formats.money(amount) + " from " + acc.getAccountNumber());
        return toDto(tx);
    }

    // ------------------------------------------------------------------ transfer

    @Override
    @Transactional
    public TransactionDto transfer(TransferRequest req, String idempotencyKey, Long senderUserId) {
        User user = userRepo.findById(senderUserId).orElseThrow(() -> BusinessException.notFound("User not found"));
        if (!passwordEncoder.matches(req.confirmPassword(), user.getPassword())) {
            throw BusinessException.badRequest("Incorrect confirmation password");
        }
        return executeTransfer(senderUserId, req.recipientAccountNumber(), req.amount(), req.description(), idempotencyKey);
    }

    @Override
    @Transactional
    public TransactionDto executeTransfer(Long senderUserId, String recipientAccountNumber, BigDecimal rawAmount,
                                          String description, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 64) {
            throw BusinessException.badRequest("A valid Idempotency-Key header is required");
        }
        String key = senderUserId + ":" + idempotencyKey.trim();

        // Idempotency: a retried request returns the original result instead of transferring again.
        var existing = idemRepo.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return txRepo.findByTransactionReferenceAndType(existing.get().getTransactionReference(), TransactionType.TRANSFER_SENT)
                    .map(this::toDto).orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, "Duplicate request"));
        }

        BigDecimal amount = validAmount(rawAmount, MAX_TRANSFER);
        Long senderId = accountRepo.findIdByUserId(senderUserId).orElseThrow(() -> BusinessException.notFound("Account not found"));
        Long recipientId = accountRepo.findIdByAccountNumber(recipientAccountNumber.trim())
                .orElseThrow(() -> BusinessException.notFound("Recipient account not found"));
        if (senderId.equals(recipientId)) throw BusinessException.badRequest("You cannot transfer money to your own account");

        // Pessimistic row locks, always taken in ascending id order to avoid deadlocks and double spending.
        List<Account> locked = accountRepo.lockAll(List.of(senderId, recipientId));
        Account sender = locked.stream().filter(a -> a.getId().equals(senderId)).findFirst().orElseThrow();
        Account recipient = locked.stream().filter(a -> a.getId().equals(recipientId)).findFirst().orElseThrow();

        if (sender.getStatus() != AccountStatus.ACTIVE) throw new BusinessException(HttpStatus.FORBIDDEN, "Your account is not active. Transfers are not allowed.");
        if (recipient.getStatus() != AccountStatus.ACTIVE) throw BusinessException.badRequest("Recipient account is not active");
        if (sender.getBalance().compareTo(amount) < 0) throw BusinessException.badRequest("Insufficient balance");

        String ref = Formats.newReference();
        try {
            idemRepo.saveAndFlush(TransactionIdempotency.builder().idempotencyKey(key).transactionReference(ref).build());
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "This transfer request was already submitted");
        }

        sender.setBalance(sender.getBalance().subtract(amount));
        recipient.setBalance(recipient.getBalance().add(amount));
        String desc = clean(description, "Fund transfer");
        Transaction sent = Transaction.builder().transactionReference(ref).type(TransactionType.TRANSFER_SENT)
                .sender(sender).receiver(recipient).amount(amount).description(desc).status(TransactionStatus.COMPLETED).build();
        Transaction received = Transaction.builder().transactionReference(ref).type(TransactionType.TRANSFER_RECEIVED)
                .sender(sender).receiver(recipient).amount(amount).description(desc).status(TransactionStatus.COMPLETED).build();
        txRepo.saveAll(List.of(sent, received));

        notifications.notifyUser(sender.getUser().getId(), NotificationType.MONEY_SENT, "Money sent",
                Formats.money(amount) + " sent to " + recipient.getUser().getFullName() + " (" + Formats.maskAccount(recipient.getAccountNumber()) + "). Ref: " + ref, true);
        notifications.notifyUser(recipient.getUser().getId(), NotificationType.MONEY_RECEIVED, "Money received",
                Formats.money(amount) + " received from " + sender.getUser().getFullName() + " (" + Formats.maskAccount(sender.getAccountNumber()) + "). Ref: " + ref, true);
        audit.log(senderUserId, "TRANSFER", "TRANSACTION", ref, Formats.money(amount) + " " + sender.getAccountNumber() + " -> " + recipient.getAccountNumber());
        return toDto(sent);
    }

    @Override
    @Transactional(readOnly = true)
    public BeneficiaryDto beneficiary(String accountNumber, Long requesterUserId) {
        Account acc = accountRepo.findByAccountNumber(accountNumber).filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> BusinessException.notFound("No active account found with this account number"));
        if (acc.getUser().getId().equals(requesterUserId)) throw BusinessException.badRequest("You cannot transfer money to your own account");
        return new BeneficiaryDto(acc.getAccountNumber(), acc.getUser().getFullName());
    }

    // ------------------------------------------------------------------ queries

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionDto> customerTransactions(Long userId, TransactionFilter f, boolean transfersOnly, int page, int size) {
        Account owner = ownerAccount(userId);
        Set<TransactionType> types = transfersOnly ? Set.of(TransactionType.TRANSFER_SENT, TransactionType.TRANSFER_RECEIVED) : null;
        Page<Transaction> p = txRepo.findAll(buildSpec(owner, f, types), PageRequest.of(page, size, NEWEST_FIRST));
        return PageResponse.of(p.map(this::toDto));
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDto customerTransaction(Long userId, Long transactionId) {
        Account owner = ownerAccount(userId);
        Transaction t = txRepo.findById(transactionId).orElseThrow(() -> BusinessException.notFound("Transaction not found"));
        boolean mine = switch (t.getType()) {
            case DEPOSIT, TRANSFER_RECEIVED -> t.getReceiver() != null && t.getReceiver().getId().equals(owner.getId());
            case WITHDRAWAL, TRANSFER_SENT -> t.getSender() != null && t.getSender().getId().equals(owner.getId());
        };
        if (!mine) throw BusinessException.notFound("Transaction not found");
        return toDto(t);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionDto> managerTransactions(TransactionFilter f, int page, int size) {
        Page<Transaction> p = txRepo.findAll(buildSpec(null, f, null), PageRequest.of(page, size, NEWEST_FIRST));
        return PageResponse.of(p.map(this::toDto));
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDto managerTransaction(Long transactionId) {
        return txRepo.findById(transactionId).map(this::toDto).orElseThrow(() -> BusinessException.notFound("Transaction not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDto> statementRows(Long userId, LocalDate from, LocalDate to) {
        Account owner = ownerAccount(userId);
        TransactionFilter f = new TransactionFilter(null, null, from, to, null);
        return txRepo.findAll(buildSpec(owner, f, null), PageRequest.of(0, 5000, Sort.by(Sort.Direction.ASC, "createdAt", "id")))
                .map(this::toDto).getContent();
    }

    // ------------------------------------------------------------------ helpers

    private Account ownerAccount(Long userId) {
        return accountRepo.findByUserId(userId).orElseThrow(() -> BusinessException.notFound("Account not found"));
    }

    /** owner == null means manager view: every operation once (TRANSFER_RECEIVED mirror rows are hidden). */
    private Specification<Transaction> buildSpec(Account owner, TransactionFilter f, Set<TransactionType> types) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (owner != null) {
                ps.add(cb.or(
                        cb.and(root.get("type").in(TransactionType.DEPOSIT, TransactionType.TRANSFER_RECEIVED), cb.equal(root.get("receiver"), owner)),
                        cb.and(root.get("type").in(TransactionType.WITHDRAWAL, TransactionType.TRANSFER_SENT), cb.equal(root.get("sender"), owner))));
            } else {
                ps.add(cb.notEqual(root.get("type"), TransactionType.TRANSFER_RECEIVED));
            }
            if (types != null) ps.add(root.get("type").in(types));
            if (f.type() != null) ps.add(cb.equal(root.get("type"), f.type()));
            if (f.search() != null && !f.search().isBlank()) {
                String s = f.search().replaceAll("[^A-Za-z0-9-]", "").toLowerCase();
                ps.add(cb.like(cb.lower(root.get("transactionReference")), "%" + s + "%"));
            }
            if (f.from() != null) ps.add(cb.greaterThanOrEqualTo(root.get("createdAt"), f.from().atStartOfDay()));
            if (f.to() != null) ps.add(cb.lessThan(root.get("createdAt"), f.to().plusDays(1).atStartOfDay()));
            if (owner == null && f.accountNumber() != null && !f.accountNumber().isBlank()) {
                Join<Transaction, Account> s = root.join("sender", JoinType.LEFT);
                Join<Transaction, Account> r = root.join("receiver", JoinType.LEFT);
                ps.add(cb.or(cb.equal(s.get("accountNumber"), f.accountNumber().trim()), cb.equal(r.get("accountNumber"), f.accountNumber().trim())));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    private BigDecimal validAmount(BigDecimal a, BigDecimal max) {
        if (a == null || a.signum() <= 0) throw BusinessException.badRequest("Amount must be greater than zero");
        if (a.stripTrailingZeros().scale() > 2) throw BusinessException.badRequest("Amount can have at most 2 decimal places");
        BigDecimal v = a.setScale(2, RoundingMode.UNNECESSARY);
        if (v.compareTo(max) > 0) throw BusinessException.badRequest("Amount exceeds the maximum allowed limit of " + Formats.money(max));
        return v;
    }

    private static String clean(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s.trim();
    }

    TransactionDto toDto(Transaction t) {
        Account s = t.getSender(), r = t.getReceiver();
        return new TransactionDto(t.getId(), t.getTransactionReference(), t.getType(),
                s == null ? null : s.getAccountNumber(), s == null ? null : s.getUser().getFullName(),
                r == null ? null : r.getAccountNumber(), r == null ? null : r.getUser().getFullName(),
                t.getAmount(), t.getDescription(), t.getStatus(), t.getCreatedAt());
    }
}
