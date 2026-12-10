package com.finova.entity;

import com.finova.enums.OtpPurpose;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "otp_verifications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OtpVerification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String email;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private OtpPurpose purpose;
    @Column(nullable = false) private String otpHash;
    @Column(columnDefinition = "TEXT") private String payload;
    @Column(nullable = false) private LocalDateTime expiryTime;
    @Column(nullable = false) private int attempts;
    @Column(nullable = false) private boolean verified;
    @Column(nullable = false, updatable = false) private LocalDateTime createdAt;
}
