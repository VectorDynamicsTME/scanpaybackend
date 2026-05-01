package com.scanpay.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class AuthResponse {
    private boolean success;
    private String message;
    private String token;
    private String refreshToken;
    private Long userId;
    private String username;
    private String fullName;
    private String phoneNumber;
    private String email;
    private BigDecimal walletBalance;
    private boolean kycVerified;
}