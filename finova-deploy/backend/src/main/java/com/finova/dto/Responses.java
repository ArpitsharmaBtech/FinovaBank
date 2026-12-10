package com.finova.dto;

import com.finova.enums.AccountStatus;
import com.finova.enums.NotificationType;
import com.finova.enums.Role;
import com.finova.enums.TransactionStatus;
import com.finova.enums.TransactionType;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Responses {
    private Responses() {}

    public record MessageResponse(String message) {}

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> of(Page<T> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    public record OtpIssuedResponse(String message, String maskedEmail, long expiresInSeconds, String devOtp) {}

    public record RegistrationResponse(String message, String fullName, String accountNumber, AccountStatus status) {}

    public record AuthResponse(String token, String tokenType, long expiresInSeconds, Long userId, Role role,
                               String fullName, String accountNumber, AccountStatus accountStatus) {}

    public record AccountDto(String accountNumber, String holderName, String accountType, LocalDateTime createdAt,
                             AccountStatus status, BigDecimal balance) {}

    public record ProfileDto(Long userId, String fullName, String email, LocalDate dateOfBirth,
                             String gender, String address, String city, String state, String pinCode,
                             String accountNumber, AccountStatus accountStatus, LocalDateTime createdAt) {}

    public record TransactionDto(Long id, String reference, TransactionType type, String senderAccount, String senderName,
                                 String receiverAccount, String receiverName, BigDecimal amount, String description,
                                 TransactionStatus status, LocalDateTime createdAt) {}

    public record CustomerDashboardDto(String fullName, String accountNumber, AccountStatus accountStatus, BigDecimal balance,
                                       BigDecimal totalDeposits, BigDecimal totalWithdrawals, BigDecimal totalTransfers,
                                       BigDecimal totalReceived, long unreadNotifications,
                                       List<TransactionDto> recentTransactions) {}

    public record BeneficiaryDto(String accountNumber, String holderName) {}

    public record NotificationDto(Long id, String title, String message, NotificationType type, boolean read, LocalDateTime createdAt) {}

    public record NotificationListResponse(List<NotificationDto> content, int page, int size, long totalElements,
                                           int totalPages, long unreadCount) {}

    public record ManagerDashboardDto(long totalCustomers, long activeAccounts, long pendingApplications, long blockedAccounts,
                                      long rejectedAccounts, BigDecimal totalDeposits, BigDecimal totalWithdrawals,
                                      BigDecimal totalTransfers, long totalTransactions) {}

    public record CustomerSummaryDto(Long userId, Long accountId, String fullName, String accountNumber, String email,
                                     AccountStatus status, BigDecimal balance, LocalDateTime registeredAt) {}

    public record CustomerDetailDto(Long userId, Long accountId, String fullName, String accountNumber, String email,
                                    AccountStatus status, BigDecimal balance, LocalDateTime registeredAt,
                                    LocalDate dateOfBirth, String gender, String address, String city, String state,
                                    String pinCode, String accountType, String applicationStatus, String rejectionReason,
                                    LocalDateTime reviewedAt) {}

    public record TypeStat(String type, long count, BigDecimal total) {}

    public record DailyStat(LocalDate date, BigDecimal deposits, BigDecimal withdrawals, BigDecimal transfers) {}

    public record AnalyticsDto(List<TypeStat> byType, List<DailyStat> daily, Map<String, Long> accountsByStatus) {}
}
