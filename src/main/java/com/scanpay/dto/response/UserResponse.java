package com.scanpay.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String phoneNumber;
    private String fullName;
    private String email;
    private String role;
    private boolean kycVerified;
    private BigDecimal walletBalance;
    private String walletCurrency;
    private String token;  // JWT token for authentication
    private LocalDateTime createdAt;
}
