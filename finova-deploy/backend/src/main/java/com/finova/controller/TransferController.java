package com.finova.controller;

import com.finova.dto.Requests.*;
import static com.finova.dto.Requests.ACCOUNT_MSG;
import static com.finova.dto.Requests.ACCOUNT_REGEX;
import com.finova.dto.Responses.*;
import com.finova.enums.TransactionType;
import com.finova.security.AuthUser;
import com.finova.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {
    private final TransactionService transactionService;

    @GetMapping("/beneficiary/{accountNumber}")
    public BeneficiaryDto beneficiary(@AuthenticationPrincipal AuthUser user, @PathVariable String accountNumber) {
        if (!accountNumber.matches(ACCOUNT_REGEX)) throw com.finova.exception.BusinessException.badRequest(ACCOUNT_MSG);
        return transactionService.beneficiary(accountNumber, user.id());
    }

    @PostMapping
    public ResponseEntity<TransactionDto> transfer(@AuthenticationPrincipal AuthUser user,
            @RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody TransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.transfer(request, idempotencyKey, user.id()));
    }

    @GetMapping("/history")
    public PageResponse<TransactionDto> history(@AuthenticationPrincipal AuthUser user,
            @RequestParam(required = false) String search, @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return transactionService.customerTransactions(user.id(), new TransactionFilter(search, type, from, to, null), true,
                Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }
}
