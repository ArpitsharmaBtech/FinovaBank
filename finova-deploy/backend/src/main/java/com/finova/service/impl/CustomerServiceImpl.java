package com.finova.service.impl;

import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;
import com.finova.entity.Account;
import com.finova.entity.OtpVerification;
import com.finova.entity.User;
import com.finova.enums.NotificationType;
import com.finova.enums.OtpPurpose;
import com.finova.enums.TransactionType;
import com.finova.exception.BusinessException;
import com.finova.repository.AccountRepository;
import com.finova.repository.NotificationRepository;
import com.finova.repository.TransactionRepository;
import com.finova.repository.UserRepository;
import com.finova.service.*;
import com.finova.util.Formats;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private static final String EMAIL_REGEX = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    private final UserRepository userRepo;
    private final AccountRepository accountRepo;
    private final TransactionRepository txRepo;
    private final NotificationRepository notificationRepo;
    private final TransactionService transactionService;
    private final NotificationService notificationService;
    private final OtpService otpService;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final com.finova.config.FinovaProperties props;

    @Override
    @Transactional(readOnly = true)
    public CustomerDashboardDto dashboard(Long userId) {
        Account a = findAccount(userId);
        Long id = a.getId();
        var recent = transactionService.customerTransactions(userId, TransactionFilter.none(), false, 0, 5).content();
        return new CustomerDashboardDto(a.getUser().getFullName(), a.getAccountNumber(), a.getStatus(), a.getBalance(),
                nz(txRepo.sumReceived(TransactionType.DEPOSIT, id)), nz(txRepo.sumSent(TransactionType.WITHDRAWAL, id)),
                nz(txRepo.sumSent(TransactionType.TRANSFER_SENT, id)), nz(txRepo.sumReceived(TransactionType.TRANSFER_RECEIVED, id)),
                notificationRepo.countByUserIdAndReadFlagFalse(userId), recent);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountDto account(Long userId) {
        Account a = findAccount(userId);
        return new AccountDto(a.getAccountNumber(), a.getUser().getFullName(), a.getAccountType(), a.getCreatedAt(), a.getStatus(), a.getBalance());
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileDto profile(Long userId) { return toProfile(findAccount(userId)); }

    @Override
    @Transactional
    public ProfileDto updateProfile(Long userId, ProfileUpdateRequest r) {
        Account a = findAccount(userId);
        User u = a.getUser();
        u.setAddress(r.address().trim()); u.setCity(r.city().trim()); u.setState(r.state().trim()); u.setPinCode(r.pinCode().trim());
        u.setGender(r.gender() == null || r.gender().isBlank() ? null : r.gender().trim());
        userRepo.save(u);
        notificationService.notifyUser(userId, NotificationType.PROFILE_UPDATED, "Profile updated", "Your profile details were updated.", false);
        auditService.log(userId, "PROFILE_UPDATE", "USER", userId, null);
        return toProfile(a);
    }

    @Override
    @Transactional
    public OtpIssuedResponse requestEmailChange(Long userId, EmailChangeRequest r) {
        User u = findAccount(userId).getUser();
        String value = r.newEmail().trim().toLowerCase();
        if (!value.matches(EMAIL_REGEX)) throw BusinessException.badRequest("Enter a valid email address");
        if (value.equalsIgnoreCase(u.getEmail())) throw BusinessException.badRequest("This is already your email address");
        if (userRepo.existsByEmailIgnoreCase(value)) throw new BusinessException(HttpStatus.CONFLICT, "Email address is already registered");
        // The OTP is sent to the NEW address, which proves the customer owns it.
        String devOtp = otpService.issue(value, OtpPurpose.CHANGE_EMAIL, userId + "|" + value);
        return new OtpIssuedResponse("OTP sent to " + Formats.maskEmail(value), Formats.maskEmail(value),
                props.getOtp().getExpiryMinutes() * 60L, devOtp);
    }

    @Override
    @Transactional
    public ProfileDto verifyEmailChange(Long userId, EmailVerifyRequest r) {
        Account a = findAccount(userId);
        User u = a.getUser();
        String value = r.newEmail().trim().toLowerCase();
        OtpVerification otp = otpService.verify(value, OtpPurpose.CHANGE_EMAIL, r.otp());
        if (!(userId + "|" + value).equals(otp.getPayload())) throw BusinessException.badRequest("Invalid OTP");
        if (userRepo.existsByEmailIgnoreCase(value)) throw new BusinessException(HttpStatus.CONFLICT, "Email address is already registered");
        String old = u.getEmail();
        u.setEmail(value);
        userRepo.save(u);
        notificationService.notifyUser(userId, NotificationType.PROFILE_UPDATED, "Email updated",
                "Your email address was changed from " + Formats.maskEmail(old) + " to " + Formats.maskEmail(value) + ".", true);
        auditService.log(userId, "EMAIL_CHANGE", "USER", userId, null);
        return toProfile(a);
    }

    @Override
    @Transactional
    public MessageResponse changePassword(Long userId, ChangePasswordRequest r) {
        User u = findAccount(userId).getUser();
        if (!passwordEncoder.matches(r.currentPassword(), u.getPassword())) throw BusinessException.badRequest("Current password is incorrect");
        if (!r.newPassword().equals(r.confirmPassword())) throw BusinessException.badRequest("Passwords do not match");
        if (passwordEncoder.matches(r.newPassword(), u.getPassword())) throw BusinessException.badRequest("New password must be different from the current password");
        u.setPassword(passwordEncoder.encode(r.newPassword()));
        userRepo.save(u);
        notificationService.notifyUser(userId, NotificationType.PASSWORD_CHANGED, "Password changed", "Your Finova password was changed.", true);
        auditService.log(userId, "PASSWORD_CHANGE", "USER", userId, null);
        return new MessageResponse("Password changed successfully");
    }

    private Account findAccount(Long userId) {
        return accountRepo.findByUserId(userId).orElseThrow(() -> BusinessException.notFound("Account not found"));
    }

    private ProfileDto toProfile(Account a) {
        User u = a.getUser();
        return new ProfileDto(u.getId(), u.getFullName(), u.getEmail(), u.getDateOfBirth(), u.getGender(),
                u.getAddress(), u.getCity(), u.getState(), u.getPinCode(), a.getAccountNumber(), a.getStatus(), u.getCreatedAt());
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO.setScale(2) : v; }
}
