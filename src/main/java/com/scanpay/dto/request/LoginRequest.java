package com.scanpay.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Username or phone number is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
}