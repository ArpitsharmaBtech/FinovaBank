package com.finova.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finova.config.FinovaProperties;
import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;
import com.finova.entity.Account;
import com.finova.entity.AccountApplication;
import com.finova.entity.OtpVerification;
import com.finova.entity.User;
import com.finova.enums.*;
import com.finova.exception.BusinessException;
import com.finova.repository.AccountApplicationRepository;
import com.finova.repository.AccountRepository;
import com.finova.repository.UserRepository;
import com.finova.security.AuthUser;
import com.finova.security.JwtService;
import com.finova.security.LoginAttemptService;
import com.finova.service.*;
import com.finova.util.Formats;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepo;
    private final AccountRepository accountRepo;
    private final AccountApplicationRepository applicationRepo;
    private final AccountService accountService;
    private final OtpService otpService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttempts;
    private final FinovaProperties props;
    private final ObjectMapper mapper;

    /** Registration data held (password already hashed) until the OTP is verified. */
    public record PendingRegistration(String fullName, String email, LocalDate dateOfBirth, String gender,
                                      String address, String city, String state, String pinCode, String passwordHash) {}

    @Override
    @Transactional
    public OtpIssuedResponse register(RegisterRequest r) {
        if (!r.password().equals(r.confirmPassword())) throw BusinessException.badRequest("Passwords do not match");
        if (Period.between(r.dateOfBirth(), LocalDate.now()).getYears() < 18) {
            throw BusinessException.badRequest("You must be at least 18 years old to open an account");
        }
        String email = r.email().trim().toLowerCase();
        if (userRepo.existsByEmailIgnoreCase(email)) throw new BusinessException(HttpStatus.CONFLICT, "Email address is already registered");

        var pending = new PendingRegistration(r.fullName().trim(), email, r.dateOfBirth(), blankToNull(r.gender()),
                r.address().trim(), r.city().trim(), r.state().trim(), r.pinCode().trim(), passwordEncoder.encode(r.password()));
        String devOtp = otpService.issue(email, OtpPurpose.REGISTER, toJson(pending));
        return otpResponse(email, devOtp);
    }

    @Override
    @Transactional
    public RegistrationResponse verifyRegistration(OtpVerifyRequest req) {
        OtpVerification otp = otpService.verify(req.email().trim().toLowerCase(), OtpPurpose.REGISTER, req.otp());
        PendingRegistration p = fromJson(otp.getPayload());
        if (userRepo.existsByEmailIgnoreCase(p.email())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Email address is already registered");
        }
        User user = userRepo.save(User.builder().fullName(p.fullName()).email(p.email())
                .dateOfBirth(p.dateOfBirth()).gender(p.gender()).address(p.address()).city(p.city()).state(p.state())
                .pinCode(p.pinCode()).password(p.passwordHash()).role(Role.CUSTOMER).build());
        Account account = accountService.open(user, AccountStatus.PENDING, null);
        applicationRepo.save(AccountApplication.builder().userId(user.getId()).applicationStatus(ApplicationStatus.PENDING).build());

        notificationService.notifyUser(user.getId(), NotificationType.ACCOUNT_CREATED, "Account created",
                "Your Finova account " + account.getAccountNumber() + " has been created and is awaiting manager approval.", true);
        notificationService.notifyManagers(NotificationType.NEW_APPLICATION, "New account application",
                user.getFullName() + " has applied for a new account (" + account.getAccountNumber() + ").");
        auditService.log(user.getId(), "REGISTER", "USER", user.getId(), "Account " + account.getAccountNumber() + " created (PENDING)");
        return new RegistrationResponse("Email verified and account created. Your application is pending manager approval.",
                user.getFullName(), account.getAccountNumber(), account.getStatus());
    }

    @Override
    @Transactional
    public OtpIssuedResponse resendOtp(ResendOtpRequest req) {
        String email = req.email().trim().toLowerCase();
        String payload = otpService.latestPayload(email, OtpPurpose.REGISTER)
                .orElseThrow(() -> BusinessException.notFound("No pending registration found for this email. Please register again."));
        return otpResponse(email, otpService.issue(email, OtpPurpose.REGISTER, payload));
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest req) {
        String id = req.identifier().trim();
        loginAttempts.checkAllowed(id.toLowerCase());
        User user = resolveUser(id).orElse(null);
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            loginAttempts.failed(id.toLowerCase());
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid account number or password");
        }
        loginAttempts.succeeded(id.toLowerCase());

        String accountNumber = null;
        AccountStatus status = null;
        if (user.getRole() == Role.CUSTOMER) {
            Account acc = accountRepo.findByUserId(user.getId()).orElseThrow(() -> new BusinessException(HttpStatus.FORBIDDEN, "No account found"));
            status = acc.getStatus();
            accountNumber = acc.getAccountNumber();
            if (status == AccountStatus.PENDING) throw new BusinessException(HttpStatus.FORBIDDEN, "Your account is awaiting manager approval. You can log in once it is approved.");
            if (status == AccountStatus.REJECTED) throw new BusinessException(HttpStatus.FORBIDDEN, "Your account application was rejected. Please contact support.");
        }
        notificationService.notifyUser(user.getId(), NotificationType.LOGIN_ALERT, "New login",
                "A new login to your Finova account was detected.", false);
        auditService.log(user.getId(), "LOGIN", "USER", user.getId(), null);
        return new AuthResponse(jwtService.generate(user), "Bearer", jwtService.getExpirySeconds(), user.getId(), user.getRole(),
                user.getFullName(), accountNumber, status);
    }

    @Override
    @Transactional
    public OtpIssuedResponse forgotPassword(ForgotPasswordRequest req) {
        String generic = "If the account exists, an OTP has been sent to its registered email address.";
        Optional<Account> acc = accountRepo.findByAccountNumber(req.accountNumber());
        if (acc.isEmpty() || acc.get().getStatus() == AccountStatus.PENDING || acc.get().getStatus() == AccountStatus.REJECTED) {
            return new OtpIssuedResponse(generic, null, props.getOtp().getExpiryMinutes() * 60L, null);
        }
        User user = acc.get().getUser();
        String devOtp = otpService.issue(user.getEmail(), OtpPurpose.RESET_PASSWORD, String.valueOf(user.getId()));
        return new OtpIssuedResponse(generic, Formats.maskEmail(user.getEmail()), props.getOtp().getExpiryMinutes() * 60L, devOtp);
    }

    @Override
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest req) {
        if (!req.newPassword().equals(req.confirmPassword())) throw BusinessException.badRequest("Passwords do not match");
        Account acc = accountRepo.findByAccountNumber(req.accountNumber()).orElseThrow(() -> BusinessException.badRequest("Invalid OTP"));
        User user = acc.getUser();
        OtpVerification otp = otpService.verify(user.getEmail(), OtpPurpose.RESET_PASSWORD, req.otp());
        if (!String.valueOf(user.getId()).equals(otp.getPayload())) throw BusinessException.badRequest("Invalid OTP");
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepo.save(user);
        notificationService.notifyUser(user.getId(), NotificationType.PASSWORD_CHANGED, "Password changed",
                "Your Finova password was reset successfully.", true);
        auditService.log(user.getId(), "PASSWORD_RESET", "USER", user.getId(), null);
        return new MessageResponse("Password reset successful. You can now log in.");
    }

    @Override
    public void logout(AuthUser user) { jwtService.revoke(user.jti(), user.expiry()); }

    private Optional<User> resolveUser(String identifier) {
        if (identifier.matches("^\\d{12}$")) {
            return accountRepo.findByAccountNumber(identifier).map(Account::getUser);
        }
        return userRepo.findByEmailIgnoreCase(identifier).filter(u -> u.getRole() == Role.BANK_MANAGER);
    }

    private OtpIssuedResponse otpResponse(String email, String devOtp) {
        return new OtpIssuedResponse("OTP sent to your email address", Formats.maskEmail(email),
                props.getOtp().getExpiryMinutes() * 60L, devOtp);
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private String toJson(Object o) {
        try { return mapper.writeValueAsString(o); } catch (JsonProcessingException e) { throw new IllegalStateException(e); }
    }

    private PendingRegistration fromJson(String json) {
        try { return mapper.readValue(json, PendingRegistration.class); } catch (JsonProcessingException e) { throw new IllegalStateException(e); }
    }
}
