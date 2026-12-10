package com.finova.service;

import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TransactionService {
    TransactionDto deposit(MoneyRequest request, Long performedBy);
    TransactionDto withdraw(MoneyRequest request, Long performedBy);

    /** Customer-facing transfer: verifies the confirmation password, then executes the transfer. */
    TransactionDto transfer(TransferRequest request, String idempotencyKey, Long senderUserId);

    /** Core atomic transfer. Never exposed through a controller without prior authentication/confirmation. */
    TransactionDto executeTransfer(Long senderUserId, String recipientAccountNumber, BigDecimal amount,
                                   String description, String idempotencyKey);

    BeneficiaryDto beneficiary(String accountNumber, Long requesterUserId);
    PageResponse<TransactionDto> customerTransactions(Long userId, TransactionFilter filter, boolean transfersOnly, int page, int size);
    TransactionDto customerTransaction(Long userId, Long transactionId);
    PageResponse<TransactionDto> managerTransactions(TransactionFilter filter, int page, int size);
    TransactionDto managerTransaction(Long transactionId);
    List<TransactionDto> statementRows(Long userId, LocalDate from, LocalDate to);
}
