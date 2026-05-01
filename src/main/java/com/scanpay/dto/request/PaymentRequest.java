package com.scanpay.dto.request;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PaymentRequest {
    private String recipient;
    private BigDecimal amount;
    private String description;
    private String recipientName;
}