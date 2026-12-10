package com.finova.service;

import com.finova.dto.Requests.MoneyRequest;
import com.finova.dto.Requests.TransferRequest;
import com.finova.dto.Responses.TransactionDto;
import com.finova.entity.Account;
import com.finova.entity.Transaction;
import com.finova.entity.TransactionIdempotency;
import com.finova.entity.User;
import com.finova.enums.AccountStatus;
import com.finova.enums.TransactionStatus;
import com.finova.enums.TransactionType;
import com.finova.exception.BusinessException;
import com.finova.repository.AccountRepository;
import com.finova.repository.TransactionIdempotencyRepository;
import com.finova.repository.TransactionRepository;
import com.finova.repository.UserRepository;
import com.finova.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {
    @Mock AccountRepository accountRepo;
    @Mock TransactionRepository txRepo;
    @Mock TransactionIdempotencyRepository idemRepo;
    @Mock UserRepository userRepo;
    @Mock NotificationService notifications;
    @Mock AuditService audit;
    @Mock PasswordEncoder encoder;
    @InjectMocks TransactionServiceImpl service;

    private Account account(long id, String number, String balance, AccountStatus status) {
        User u = User.builder().id(id).fullName("User " + id).build();
        return Account.builder().id(id).accountNumber(number).user(u).accountType("SAVINGS")
                .balance(new BigDecimal(balance)).status(status).build();
    }

    private MoneyRequest money(String acc, String amount) { return new MoneyRequest(acc, new BigDecimal(amount), "test"); }

    // ---------------- deposit ----------------
    @Test
    void depositIncreasesBalanceAndCreatesTransaction() {
        Account acc = account(1, "100000000001", "1000.00", AccountStatus.ACTIVE);
        when(accountRepo.findForUpdate("100000000001")).thenReturn(Optional.of(acc));
        when(txRepo.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        TransactionDto dto = service.deposit(money("100000000001", "500.25"), 99L);

        assertEquals(0, new BigDecimal("1500.25").compareTo(acc.getBalance()));
        assertEquals(TransactionType.DEPOSIT, dto.type());
        assertNotNull(dto.reference());
        verify(notifications).notifyUser(eq(1L), any(), anyString(), anyString(), eq(true));
    }

    @Test
    void depositRejectsInvalidAmounts() {
        assertThrows(BusinessException.class, () -> service.deposit(money("100000000001", "0"), 99L));
        assertThrows(BusinessException.class, () -> service.deposit(money("100000000001", "-5"), 99L));
        assertThrows(BusinessException.class, () -> service.deposit(money("100000000001", "10.123"), 99L));
        verifyNoInteractions(accountRepo);
    }

    @Test
    void depositRejectedForInactiveAccount() {
        when(accountRepo.findForUpdate("100000000001")).thenReturn(Optional.of(account(1, "100000000001", "0.00", AccountStatus.PENDING)));
        assertThrows(BusinessException.class, () -> service.deposit(money("100000000001", "100"), 99L));
    }

    // ---------------- withdrawal ----------------
    @Test
    void withdrawalWithInsufficientBalanceIsRejectedAndBalanceUnchanged() {
        Account acc = account(1, "100000000001", "100.00", AccountStatus.ACTIVE);
        when(accountRepo.findForUpdate("100000000001")).thenReturn(Optional.of(acc));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.withdraw(money("100000000001", "100.01"), 99L));
        assertTrue(ex.getMessage().contains("Insufficient"));
        assertEquals(0, new BigDecimal("100.00").compareTo(acc.getBalance()));
        verify(txRepo, never()).save(any());
    }

    @Test
    void withdrawalRejectedForBlockedAccount() {
        when(accountRepo.findForUpdate("100000000001")).thenReturn(Optional.of(account(1, "100000000001", "500.00", AccountStatus.BLOCKED)));
        assertThrows(BusinessException.class, () -> service.withdraw(money("100000000001", "10"), 99L));
    }

    @Test
    void withdrawalReducesBalance() {
        Account acc = account(1, "100000000001", "500.00", AccountStatus.ACTIVE);
        when(accountRepo.findForUpdate("100000000001")).thenReturn(Optional.of(acc));
        when(txRepo.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));
        service.withdraw(money("100000000001", "500.00"), 99L);
        assertEquals(0, BigDecimal.ZERO.compareTo(acc.getBalance()));
    }

    // ---------------- transfer ----------------
    @Test
    void transferMovesMoneyAtomicallyAndStoresBothSides() {
        Account sender = account(1, "100000000001", "1000.00", AccountStatus.ACTIVE);
        Account receiver = account(2, "100000000002", "200.00", AccountStatus.ACTIVE);
        when(accountRepo.findIdByUserId(1L)).thenReturn(Optional.of(1L));
        when(accountRepo.findIdByAccountNumber("100000000002")).thenReturn(Optional.of(2L));
        when(accountRepo.lockAll(any())).thenReturn(List.of(sender, receiver));

        TransactionDto dto = service.executeTransfer(1L, "100000000002", new BigDecimal("300.00"), "rent", "key-1");

        assertEquals(0, new BigDecimal("700.00").compareTo(sender.getBalance()));
        assertEquals(0, new BigDecimal("500.00").compareTo(receiver.getBalance()));
        assertEquals(TransactionType.TRANSFER_SENT, dto.type());
        verify(idemRepo).saveAndFlush(any(TransactionIdempotency.class));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<Transaction>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(txRepo).saveAll(saved.capture());
        List<Transaction> rows = new java.util.ArrayList<>();
        saved.getValue().forEach(rows::add);
        assertEquals(2, rows.size());
        assertEquals(rows.get(0).getTransactionReference(), rows.get(1).getTransactionReference());
        assertEquals(TransactionType.TRANSFER_SENT, rows.get(0).getType());
        assertEquals(TransactionType.TRANSFER_RECEIVED, rows.get(1).getType());
        verify(notifications, times(2)).notifyUser(anyLong(), any(), anyString(), anyString(), eq(true));
    }

    @Test
    void transferToOwnAccountIsRejected() {
        when(accountRepo.findIdByUserId(1L)).thenReturn(Optional.of(1L));
        when(accountRepo.findIdByAccountNumber("100000000001")).thenReturn(Optional.of(1L));
        assertThrows(BusinessException.class, () -> service.executeTransfer(1L, "100000000001", new BigDecimal("10"), null, "k"));
        verify(accountRepo, never()).lockAll(any());
    }

    @Test
    void transferWithInsufficientBalanceIsRejected() {
        Account sender = account(1, "100000000001", "100.00", AccountStatus.ACTIVE);
        Account receiver = account(2, "100000000002", "0.00", AccountStatus.ACTIVE);
        when(accountRepo.findIdByUserId(1L)).thenReturn(Optional.of(1L));
        when(accountRepo.findIdByAccountNumber("100000000002")).thenReturn(Optional.of(2L));
        when(accountRepo.lockAll(any())).thenReturn(List.of(sender, receiver));
        assertThrows(BusinessException.class, () -> service.executeTransfer(1L, "100000000002", new BigDecimal("100.01"), null, "k"));
        assertEquals(0, new BigDecimal("100.00").compareTo(sender.getBalance()));
        verify(txRepo, never()).saveAll(any());
    }

    @Test
    void transferToBlockedRecipientIsRejected() {
        Account sender = account(1, "100000000001", "100.00", AccountStatus.ACTIVE);
        Account receiver = account(2, "100000000002", "0.00", AccountStatus.BLOCKED);
        when(accountRepo.findIdByUserId(1L)).thenReturn(Optional.of(1L));
        when(accountRepo.findIdByAccountNumber("100000000002")).thenReturn(Optional.of(2L));
        when(accountRepo.lockAll(any())).thenReturn(List.of(sender, receiver));
        assertThrows(BusinessException.class, () -> service.executeTransfer(1L, "100000000002", new BigDecimal("10"), null, "k"));
    }

    @Test
    void duplicateTransferWithSameIdempotencyKeyReturnsOriginalAndDoesNotMoveMoneyAgain() {
        Account sender = account(1, "100000000001", "700.00", AccountStatus.ACTIVE);
        Account receiver = account(2, "100000000002", "500.00", AccountStatus.ACTIVE);
        Transaction original = Transaction.builder().id(5L).transactionReference("FNV20260101ABCDEFGHJK").type(TransactionType.TRANSFER_SENT)
                .sender(sender).receiver(receiver).amount(new BigDecimal("300.00")).status(TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now()).build();
        when(idemRepo.findByIdempotencyKey("1:dup-key")).thenReturn(Optional.of(
                TransactionIdempotency.builder().idempotencyKey("1:dup-key").transactionReference("FNV20260101ABCDEFGHJK").build()));
        when(txRepo.findByTransactionReferenceAndType("FNV20260101ABCDEFGHJK", TransactionType.TRANSFER_SENT)).thenReturn(Optional.of(original));

        TransactionDto dto = service.executeTransfer(1L, "100000000002", new BigDecimal("300.00"), null, "dup-key");

        assertEquals("FNV20260101ABCDEFGHJK", dto.reference());
        verify(accountRepo, never()).lockAll(any());
        assertEquals(0, new BigDecimal("700.00").compareTo(sender.getBalance()));
    }

    @Test
    void transferRequiresIdempotencyKey() {
        assertThrows(BusinessException.class, () -> service.executeTransfer(1L, "100000000002", BigDecimal.TEN, null, " "));
    }

    @Test
    void transferWithWrongConfirmationPasswordIsRejected() {
        User u = User.builder().id(1L).password("hash").build();
        when(userRepo.findById(1L)).thenReturn(Optional.of(u));
        when(encoder.matches("bad", "hash")).thenReturn(false);
        TransferRequest req = new TransferRequest("100000000002", BigDecimal.TEN, null, "bad");
        assertThrows(BusinessException.class, () -> service.transfer(req, "k", 1L));
        verify(accountRepo, never()).lockAll(any());
    }
}
