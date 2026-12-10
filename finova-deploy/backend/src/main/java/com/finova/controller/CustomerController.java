package com.finova.controller;

import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;
import com.finova.enums.TransactionType;
import com.finova.security.AuthUser;
import com.finova.service.CustomerService;
import com.finova.service.StatementService;
import com.finova.service.StatementService.StatementFile;
import com.finova.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** All customer data is resolved from the authenticated JWT principal - never from an id sent by the client. */
@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;
    private final TransactionService transactionService;
    private final StatementService statementService;

    @GetMapping("/dashboard")
    public CustomerDashboardDto dashboard(@AuthenticationPrincipal AuthUser user) { return customerService.dashboard(user.id()); }

    @GetMapping("/account")
    public AccountDto account(@AuthenticationPrincipal AuthUser user) { return customerService.account(user.id()); }

    @GetMapping("/profile")
    public ProfileDto profile(@AuthenticationPrincipal AuthUser user) { return customerService.profile(user.id()); }

    @PutMapping("/profile")
    public ProfileDto updateProfile(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ProfileUpdateRequest request) {
        return customerService.updateProfile(user.id(), request);
    }

    @PostMapping("/profile/email-change")
    public OtpIssuedResponse requestEmailChange(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody EmailChangeRequest request) {
        return customerService.requestEmailChange(user.id(), request);
    }

    @PostMapping("/profile/email-change/verify")
    public ProfileDto verifyEmailChange(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody EmailVerifyRequest request) {
        return customerService.verifyEmailChange(user.id(), request);
    }

    @PutMapping("/change-password")
    public MessageResponse changePassword(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ChangePasswordRequest request) {
        return customerService.changePassword(user.id(), request);
    }

    @GetMapping("/transactions")
    public PageResponse<TransactionDto> transactions(@AuthenticationPrincipal AuthUser user,
            @RequestParam(required = false) String search, @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return transactionService.customerTransactions(user.id(), new TransactionFilter(search, type, from, to, null), false,
                Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }

    @GetMapping("/transactions/{id}")
    public TransactionDto transaction(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return transactionService.customerTransaction(user.id(), id);
    }

    @GetMapping("/statement")
    public ResponseEntity<byte[]> statement(@AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "pdf") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        StatementFile f = statementService.generate(user.id(), from, to, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.filename()).build().toString())
                .contentType(MediaType.parseMediaType(f.contentType()))
                .body(f.bytes());
    }
}
