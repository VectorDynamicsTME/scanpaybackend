package com.scanpay.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionResponse {
    private boolean success;
    private String transactionId;
    private String type;
    private BigDecimal amount;
    private String currency;
    private String recipient;
    private String recipientName;
    private String description;
    private String status;
    private LocalDateTime createdAt;
}