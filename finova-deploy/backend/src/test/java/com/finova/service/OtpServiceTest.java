package com.finova.service;

import com.finova.config.FinovaProperties;
import com.finova.entity.OtpVerification;
import com.finova.enums.OtpPurpose;
import com.finova.exception.BusinessException;
import com.finova.repository.OtpVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {
    private static final String EMAIL = "user@gmail.com";
    @Mock OtpVerificationRepository repo;
    @Mock EmailService sms;
    OtpService service;

    @BeforeEach
    void setUp() {
        FinovaProperties props = new FinovaProperties();
        props.getJwt().setSecret("unit-test-secret-unit-test-secret-1234");
        service = new OtpService(repo, sms, props);
    }

    private String issueAndCapture(OtpVerification[] saved) {
        when(repo.save(any(OtpVerification.class))).thenAnswer(i -> { saved[0] = i.getArgument(0); return saved[0]; });
        service.issue(EMAIL, OtpPurpose.REGISTER, "payload");
        ArgumentCaptor<String> msg = ArgumentCaptor.forClass(String.class);
        verify(sms).send(eq(EMAIL), anyString(), msg.capture());
        Matcher m = Pattern.compile("\\b(\\d{6})\\b").matcher(msg.getValue());
        assertTrue(m.find());
        return m.group(1);
    }

    @Test
    void otpIsStoredHashedNeverInPlainText() {
        OtpVerification[] saved = new OtpVerification[1];
        String otp = issueAndCapture(saved);
        assertNotEquals(otp, saved[0].getOtpHash());
        assertFalse(saved[0].getOtpHash().contains(otp));
        assertTrue(saved[0].getExpiryTime().isAfter(LocalDateTime.now().plusMinutes(4)));
        assertTrue(saved[0].getExpiryTime().isBefore(LocalDateTime.now().plusMinutes(6)));
    }

    @Test
    void correctOtpVerifies() {
        OtpVerification[] saved = new OtpVerification[1];
        String otp = issueAndCapture(saved);
        when(repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(EMAIL, OtpPurpose.REGISTER)).thenReturn(Optional.of(saved[0]));
        OtpVerification result = service.verify(EMAIL, OtpPurpose.REGISTER, otp);
        assertTrue(result.isVerified());
    }

    @Test
    void wrongOtpIncrementsAttempts() {
        OtpVerification[] saved = new OtpVerification[1];
        String otp = issueAndCapture(saved);
        String wrong = otp.equals("999999") ? "000000" : "999999";
        saved[0].setId(7L);
        when(repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(EMAIL, OtpPurpose.REGISTER)).thenReturn(Optional.of(saved[0]));
        assertThrows(BusinessException.class, () -> service.verify(EMAIL, OtpPurpose.REGISTER, wrong));
        verify(repo).incrementAttempts(7L);
    }

    @Test
    void expiredOtpIsRejected() {
        OtpVerification o = OtpVerification.builder().id(1L).email(EMAIL).purpose(OtpPurpose.REGISTER).otpHash("x")
                .expiryTime(LocalDateTime.now().minusMinutes(1)).attempts(0).createdAt(LocalDateTime.now().minusMinutes(6)).build();
        when(repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(EMAIL, OtpPurpose.REGISTER)).thenReturn(Optional.of(o));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.verify(EMAIL, OtpPurpose.REGISTER, "123456"));
        assertTrue(ex.getMessage().toLowerCase().contains("expired"));
    }

    @Test
    void tooManyAttemptsAreBlockedEvenWithCorrectOtp() {
        OtpVerification o = OtpVerification.builder().id(1L).email(EMAIL).purpose(OtpPurpose.REGISTER).otpHash("x")
                .expiryTime(LocalDateTime.now().plusMinutes(3)).attempts(5).createdAt(LocalDateTime.now()).build();
        when(repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(EMAIL, OtpPurpose.REGISTER)).thenReturn(Optional.of(o));
        assertThrows(BusinessException.class, () -> service.verify(EMAIL, OtpPurpose.REGISTER, "123456"));
        verify(repo, never()).incrementAttempts(anyLong());
    }

    @Test
    void resendWithinCooldownIsRejected() {
        OtpVerification recent = OtpVerification.builder().createdAt(LocalDateTime.now()).build();
        when(repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(EMAIL, OtpPurpose.REGISTER)).thenReturn(Optional.of(recent));
        assertThrows(BusinessException.class, () -> service.issue(EMAIL, OtpPurpose.REGISTER, "p"));
        verifyNoInteractions(sms);
    }

    @Test
    void emailSendFailureGivesFriendlyError() {
        when(repo.save(any(OtpVerification.class))).thenAnswer(i -> i.getArgument(0));
        doThrow(new RuntimeException("smtp down")).when(sms).send(anyString(), anyString(), anyString());
        BusinessException ex = assertThrows(BusinessException.class, () -> service.issue(EMAIL, OtpPurpose.REGISTER, "p"));
        assertEquals(503, ex.getStatus().value());
    }
}
