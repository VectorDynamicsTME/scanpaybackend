package com.scanpay.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String transactionId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String type;  // AIRTIME, BILL_PAYMENT, TRANSFER, DEPOSIT, WITHDRAWAL, PAYMENT

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency = "UGX";

    private String recipient;  // Phone number or account

    private String recipientName;

    private String merchantCode;

    private String description;

    @Column(nullable = false)
    private String status;  // PENDING, COMPLETED, FAILED, REFUNDED

    private String provider;  // MTN, AIRTEL, URA, UMEME, etc.

    private String externalReference;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (transactionId == null) {
            transactionId = "TXN" + System.currentTimeMillis() + (int)(Math.random() * 10000);
        }
        if (status == null) {
            status = "PENDING";
        }
    }
}