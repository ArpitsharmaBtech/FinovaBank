package com.finova.entity;

import com.finova.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "account_applications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private ApplicationStatus applicationStatus;
    private String rejectionReason;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    @Column(nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
