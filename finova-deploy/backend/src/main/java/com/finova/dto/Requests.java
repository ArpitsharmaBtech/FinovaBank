package com.finova.dto;

import com.finova.enums.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class Requests {
    private Requests() {}

    public static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$";
    public static final String PASSWORD_MSG = "Password must be 8-64 characters with upper, lower, digit and special character";
    public static final String ACCOUNT_REGEX = "^\\d{12}$";
    public static final String ACCOUNT_MSG = "Account number must be 12 digits";
    public static final String OTP_REGEX = "^\\d{6}$";
    public static final String OTP_MSG = "OTP must be 6 digits";

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotNull @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
            @Size(max = 20) String gender,
            @NotBlank @Size(max = 300) String address,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Pattern(regexp = "^[1-9]\\d{5}$", message = "Enter a valid 6-digit PIN code") String pinCode,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG) String password,
            @NotBlank String confirmPassword) {}

    public record OtpVerifyRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Pattern(regexp = OTP_REGEX, message = OTP_MSG) String otp) {}

    public record ResendOtpRequest(
            @NotBlank @Email @Size(max = 150) String email) {}

    public record LoginRequest(
            @NotBlank @Size(max = 150) String identifier,
            @NotBlank @Size(max = 100) String password) {}

    public record ForgotPasswordRequest(
            @NotBlank @Pattern(regexp = ACCOUNT_REGEX, message = ACCOUNT_MSG) String accountNumber) {}

    public record ResetPasswordRequest(
            @NotBlank @Pattern(regexp = ACCOUNT_REGEX, message = ACCOUNT_MSG) String accountNumber,
            @NotBlank @Pattern(regexp = OTP_REGEX, message = OTP_MSG) String otp,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG) String newPassword,
            @NotBlank String confirmPassword) {}

    public record ProfileUpdateRequest(
            @NotBlank @Size(max = 300) String address,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Pattern(regexp = "^[1-9]\\d{5}$", message = "Enter a valid 6-digit PIN code") String pinCode,
            @Size(max = 20) String gender) {}

    public record EmailChangeRequest(
            @NotBlank @Email @Size(max = 150) String newEmail) {}

    public record EmailVerifyRequest(
            @NotBlank @Email @Size(max = 150) String newEmail,
            @NotBlank @Pattern(regexp = OTP_REGEX, message = OTP_MSG) String otp) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MSG) String newPassword,
            @NotBlank String confirmPassword) {}

    public record TransferRequest(
            @NotBlank @Pattern(regexp = ACCOUNT_REGEX, message = ACCOUNT_MSG) String recipientAccountNumber,
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
            @Digits(integer = 10, fraction = 2, message = "Amount can have at most 2 decimal places") BigDecimal amount,
            @Size(max = 255) String description,
            @NotBlank(message = "Please confirm with your password") String confirmPassword) {}

    public record MoneyRequest(
            @NotBlank @Pattern(regexp = ACCOUNT_REGEX, message = ACCOUNT_MSG) String accountNumber,
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
            @Digits(integer = 10, fraction = 2, message = "Amount can have at most 2 decimal places") BigDecimal amount,
            @Size(max = 255) String description) {}

    public record RejectRequest(@Size(max = 255) String reason) {}

    public record TransactionFilter(String search, TransactionType type, LocalDate from, LocalDate to, String accountNumber) {
        public static TransactionFilter none() { return new TransactionFilter(null, null, null, null, null); }
    }
}
