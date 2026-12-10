package com.finova.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finova.config.FinovaProperties;
import com.finova.dto.Requests.*;
import com.finova.dto.Responses.*;
import com.finova.entity.Account;
import com.finova.entity.OtpVerification;
import com.finova.entity.User;
import com.finova.enums.AccountStatus;
import com.finova.enums.OtpPurpose;
import com.finova.enums.Role;
import com.finova.exception.BusinessException;
import com.finova.repository.AccountApplicationRepository;
import com.finova.repository.AccountRepository;
import com.finova.repository.UserRepository;
import com.finova.security.JwtService;
import com.finova.security.LoginAttemptService;
import com.finova.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {
    @Mock UserRepository userRepo;
    @Mock AccountRepository accountRepo;
    @Mock AccountApplicationRepository applicationRepo;
    @Mock AccountService accountService;
    @Mock OtpService otpService;
    @Mock NotificationService notificationService;
    @Mock AuditService auditService;
    @Mock JwtService jwtService;
    @Mock LoginAttemptService loginAttempts;

    PasswordEncoder encoder = new BCryptPasswordEncoder();
    ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    FinovaProperties props = new FinovaProperties();
    AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(userRepo, accountRepo, applicationRepo, accountService, otpService, notificationService,
                auditService, encoder, jwtService, loginAttempts, props, mapper);
    }

    private RegisterRequest request(String password, String confirm, LocalDate dob) {
        return new RegisterRequest("Test User", "Test@Example.com", dob, "Male", "1 Street", "Pune", "Maharashtra", "411001", password, confirm);
    }

    @Test
    void registrationSendsOtpAndHashesPasswordInPendingPayload() {
        when(otpService.issue(eq("test@example.com"), eq(OtpPurpose.REGISTER), anyString())).thenReturn("123456");
        OtpIssuedResponse res = service.register(request("Strong@123", "Strong@123", LocalDate.of(1995, 1, 1)));
        assertEquals("123456", res.devOtp());
        assertEquals("te****@example.com", res.maskedEmail());
        verify(otpService).issue(eq("test@example.com"), eq(OtpPurpose.REGISTER), argThat(json -> !json.contains("Strong@123") && json.contains("test@example.com")));
        verify(userRepo, never()).save(any());   // user is created only after OTP verification
    }

    @Test
    void registrationRejectsDuplicateEmail() {
        when(userRepo.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.register(request("Strong@123", "Strong@123", LocalDate.of(1995, 1, 1))));
        assertEquals(409, ex.getStatus().value());
    }

    @Test
    void registrationRejectsPasswordMismatchAndMinors() {
        assertThrows(BusinessException.class, () -> service.register(request("Strong@123", "Other@123", LocalDate.of(1995, 1, 1))));
        assertThrows(BusinessException.class, () -> service.register(request("Strong@123", "Strong@123", LocalDate.now().minusYears(10))));
    }

    @Test
    void verifiedRegistrationCreatesPendingAccountWithGeneratedNumber() throws Exception {
        var pending = new AuthServiceImpl.PendingRegistration("Test User", "test@example.com", LocalDate.of(1995, 1, 1),
                "Male", "1 Street", "Pune", "Maharashtra", "411001", encoder.encode("Strong@123"));
        OtpVerification otp = OtpVerification.builder().payload(mapper.writeValueAsString(pending)).build();
        when(otpService.verify("test@example.com", OtpPurpose.REGISTER, "123456")).thenReturn(otp);
        when(userRepo.save(any(User.class))).thenAnswer(i -> { User u = i.getArgument(0); u.setId(10L); return u; });
        when(accountService.open(any(User.class), eq(AccountStatus.PENDING), isNull())).thenAnswer(i ->
                Account.builder().accountNumber("123456789012").user(i.getArgument(0)).balance(BigDecimal.ZERO).status(AccountStatus.PENDING).build());

        RegistrationResponse res = service.verifyRegistration(new OtpVerifyRequest("test@example.com", "123456"));

        assertEquals("123456789012", res.accountNumber());
        assertEquals(12, res.accountNumber().length());
        assertEquals(AccountStatus.PENDING, res.status());
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepo).save(saved.capture());
        assertEquals(Role.CUSTOMER, saved.getValue().getRole());
        assertNotEquals("Strong@123", saved.getValue().getPassword());
        verify(notificationService).notifyManagers(any(), anyString(), anyString());
    }

    @Test
    void loginWithWrongPasswordFailsAndIsCounted() {
        User u = User.builder().id(1L).password(encoder.encode("Right@123")).role(Role.CUSTOMER).build();
        when(accountRepo.findByAccountNumber("123456789012")).thenReturn(Optional.of(Account.builder().user(u).build()));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.login(new LoginRequest("123456789012", "Wrong@123")));
        assertEquals(401, ex.getStatus().value());
        verify(loginAttempts).failed("123456789012");
    }

    @Test
    void pendingAccountCannotLogIn() {
        User u = User.builder().id(1L).password(encoder.encode("Right@123")).role(Role.CUSTOMER).build();
        Account a = Account.builder().accountNumber("123456789012").user(u).status(AccountStatus.PENDING).build();
        when(accountRepo.findByAccountNumber("123456789012")).thenReturn(Optional.of(a));
        when(accountRepo.findByUserId(1L)).thenReturn(Optional.of(a));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.login(new LoginRequest("123456789012", "Right@123")));
        assertEquals(403, ex.getStatus().value());
        verify(jwtService, never()).generate(any());
    }

    @Test
    void activeCustomerLogsInAndReceivesToken() {
        User u = User.builder().id(1L).fullName("Test").password(encoder.encode("Right@123")).role(Role.CUSTOMER).build();
        Account a = Account.builder().accountNumber("123456789012").user(u).status(AccountStatus.ACTIVE).build();
        when(accountRepo.findByAccountNumber("123456789012")).thenReturn(Optional.of(a));
        when(accountRepo.findByUserId(1L)).thenReturn(Optional.of(a));
        when(jwtService.generate(u)).thenReturn("jwt-token");
        AuthResponse res = service.login(new LoginRequest("123456789012", "Right@123"));
        assertEquals("jwt-token", res.token());
        assertEquals(Role.CUSTOMER, res.role());
    }

    @Test
    void managerLogsInWithEmailButCustomersCannotUseEmail() {
        User manager = User.builder().id(2L).fullName("Mgr").email("manager@finova.com").password(encoder.encode("Manager@123")).role(Role.BANK_MANAGER).build();
        when(userRepo.findByEmailIgnoreCase("manager@finova.com")).thenReturn(Optional.of(manager));
        when(jwtService.generate(manager)).thenReturn("mgr-token");
        assertEquals("mgr-token", service.login(new LoginRequest("manager@finova.com", "Manager@123")).token());

        User customer = User.builder().id(3L).email("c@example.com").password(encoder.encode("Right@123")).role(Role.CUSTOMER).build();
        when(userRepo.findByEmailIgnoreCase("c@example.com")).thenReturn(Optional.of(customer));
        assertThrows(BusinessException.class, () -> service.login(new LoginRequest("c@example.com", "Right@123")));
    }
}
