package com.finova.service;

import com.finova.config.FinovaProperties;
import com.finova.entity.OtpVerification;
import com.finova.enums.OtpPurpose;
import com.finova.exception.BusinessException;
import com.finova.repository.OtpVerificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

/** Generates, stores (as HMAC hash), expires, rate-limits and verifies OTPs. Plain OTPs are never stored. */
@Service
@RequiredArgsConstructor
public class OtpService {
    private final OtpVerificationRepository repo;
    private final EmailService email;
    private final FinovaProperties props;
    private final SecureRandom random = new SecureRandom();

    /** Issues a new OTP to the given email address. Returns the OTP only when dev exposure is enabled, otherwise null. */
    @Transactional
    public String issue(String target, OtpPurpose purpose, String payload) {
        int cooldown = props.getOtp().getResendCooldownSeconds();
        repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(target, purpose).ifPresent(last -> {
            if (last.getCreatedAt().isAfter(LocalDateTime.now().minusSeconds(cooldown))) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + cooldown + " seconds before requesting another OTP");
            }
        });
        String otp = String.format("%06d", random.nextInt(1_000_000));
        LocalDateTime now = LocalDateTime.now();
        repo.save(OtpVerification.builder()
                .email(target).purpose(purpose).otpHash(hash(target, purpose, otp)).payload(payload)
                .expiryTime(now.plusMinutes(props.getOtp().getExpiryMinutes())).attempts(0).verified(false).createdAt(now)
                .build());
        try {
            email.send(target, "Your Finova verification code",
                    "Your Finova OTP is " + otp + ".\n\nIt is valid for " + props.getOtp().getExpiryMinutes()
                    + " minutes. Do not share it with anyone.\n\nIf you did not request this, please ignore this email.");
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(OtpService.class).error("OTP email failed to {}: {}", target, e.getMessage());
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not send the OTP email right now. Please check the email address or try again shortly.");
        }
        boolean expose = props.getOtp().isExposeInResponse() && !props.getMail().isSmtp();
        return expose ? otp : null;
    }

    @Transactional
    public OtpVerification verify(String target, OtpPurpose purpose, String otp) {
        OtpVerification o = repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(target, purpose)
                .orElseThrow(() -> BusinessException.badRequest("No pending OTP found. Please request a new OTP."));
        if (o.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw BusinessException.badRequest("OTP has expired. Please request a new OTP.");
        }
        if (o.getAttempts() >= props.getOtp().getMaxAttempts()) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "Too many incorrect attempts. Please request a new OTP.");
        }
        boolean ok = MessageDigest.isEqual(hash(target, purpose, otp).getBytes(StandardCharsets.UTF_8),
                o.getOtpHash().getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            repo.incrementAttempts(o.getId());
            throw BusinessException.badRequest("Invalid OTP");
        }
        o.setVerified(true);
        return repo.save(o);
    }

    public Optional<String> latestPayload(String target, OtpPurpose purpose) {
        return repo.findTopByEmailAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(target, purpose)
                .map(OtpVerification::getPayload);
    }

    private String hash(String target, OtpPurpose purpose, String otp) {
        try {
            String secret = props.getOtp().getSecret().isBlank() ? props.getJwt().getSecret() : props.getOtp().getSecret();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((target + ":" + purpose + ":" + otp).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash OTP", e);
        }
    }
}
