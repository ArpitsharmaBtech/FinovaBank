package com.finova.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "transaction_idempotency")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TransactionIdempotency {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true) private String idempotencyKey;
    @Column(nullable = false) private String transactionReference;
    @Column(nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
