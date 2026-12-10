package com.finova.controller;

import com.finova.dto.Requests.*;
import static com.finova.dto.Requests.ACCOUNT_MSG;
import static com.finova.dto.Requests.ACCOUNT_REGEX;
import com.finova.dto.Responses.*;
import com.finova.enums.AccountStatus;
import com.finova.enums.TransactionType;
import com.finova.exception.BusinessException;
import com.finova.security.AuthUser;
import com.finova.service.ManagerService;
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
@RequestMapping("/api/manager")
@RequiredArgsConstructor
public class ManagerController {
    private final ManagerService managerService;
    private final TransactionService transactionService;

    @GetMapping("/dashboard")
    public ManagerDashboardDto dashboard() { return managerService.dashboard(); }

    @GetMapping("/analytics")
    public AnalyticsDto analytics() { return managerService.analytics(); }

    @GetMapping("/customers")
    public PageResponse<CustomerSummaryDto> customers(
            @RequestParam(required = false) String search, @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "registered") String sortBy, @RequestParam(defaultValue = "desc") String direction) {
        return managerService.customers(search, status, Math.max(page, 0), Math.min(Math.max(size, 1), 100), sortBy, direction);
    }

    @GetMapping("/customers/{accountNumber}")
    public CustomerDetailDto customer(@PathVariable String accountNumber) {
        if (!accountNumber.matches(ACCOUNT_REGEX)) throw BusinessException.badRequest(ACCOUNT_MSG);
        return managerService.customerByAccountNumber(accountNumber);
    }

    @PutMapping("/customers/{id}/approve")
    public CustomerDetailDto approve(@AuthenticationPrincipal AuthUser m, @PathVariable Long id) { return managerService.approve(id, m.id()); }

    @PutMapping("/customers/{id}/reject")
    public CustomerDetailDto reject(@AuthenticationPrincipal AuthUser m, @PathVariable Long id, @Valid @RequestBody(required = false) RejectRequest body) {
        return managerService.reject(id, m.id(), body == null ? null : body.reason());
    }

    @PutMapping("/customers/{id}/block")
    public CustomerDetailDto block(@AuthenticationPrincipal AuthUser m, @PathVariable Long id) { return managerService.block(id, m.id()); }

    @PutMapping("/customers/{id}/unblock")
    public CustomerDetailDto unblock(@AuthenticationPrincipal AuthUser m, @PathVariable Long id) { return managerService.unblock(id, m.id()); }

    @PostMapping("/deposits")
    public ResponseEntity<TransactionDto> deposit(@AuthenticationPrincipal AuthUser m, @Valid @RequestBody MoneyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.deposit(request, m.id()));
    }

    @PostMapping("/withdrawals")
    public ResponseEntity<TransactionDto> withdraw(@AuthenticationPrincipal AuthUser m, @Valid @RequestBody MoneyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.withdraw(request, m.id()));
    }

    @GetMapping("/transactions")
    public PageResponse<TransactionDto> transactions(
            @RequestParam(required = false) String search, @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return transactionService.managerTransactions(new TransactionFilter(search, type, from, to, accountNumber),
                Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }

    @GetMapping("/transactions/{id}")
    public TransactionDto transaction(@PathVariable Long id) { return transactionService.managerTransaction(id); }
}
