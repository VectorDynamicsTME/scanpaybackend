package com.scanpay.controller;

import com.scanpay.dto.request.LoginRequest;
import com.scanpay.dto.request.RegisterRequest;
import com.scanpay.dto.response.ApiResponse;
import com.scanpay.dto.response.AuthResponse;
import com.scanpay.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("POST /auth/register - Phone: {}", request.getPhoneNumber());
        AuthResponse response = authService.register(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        log.info("POST /auth/login - Username: {}", request.getUsername());
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@RequestHeader("Authorization") String refreshToken) {
        log.info("POST /auth/refresh");
        String token = refreshToken.substring(7); // Remove "Bearer " prefix
        AuthResponse response = authService.refreshToken(token);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<String>> verifyOtp(
            @RequestParam String phoneNumber,
            @RequestParam String otp) {
        log.info("POST /auth/verify-otp - Phone: {}", phoneNumber);
        authService.verifyOtp(phoneNumber, otp);
        return ResponseEntity.ok(ApiResponse.success("Phone number verified successfully"));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<String>> resendOtp(@RequestParam String phoneNumber) {
        log.info("POST /auth/resend-otp - Phone: {}", phoneNumber);
        authService.resendOtp(phoneNumber);
        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully"));
    }
}