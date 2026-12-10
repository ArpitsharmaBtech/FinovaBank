package com.finova.entity;

import com.finova.enums.TransactionStatus;
import com.finova.enums.TransactionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, updatable = false) private String transactionReference;
    @Enumerated(EnumType.STRING) @Column(name = "transaction_type", nullable = false, updatable = false)
    private TransactionType type;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "sender_account_id", updatable = false)
    private Account sender;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "receiver_account_id", updatable = false)
    private Account receiver;
    @Column(nullable = false, updatable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(updatable = false) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private TransactionStatus status;
    @Column(nullable = false, updatable = false) private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
