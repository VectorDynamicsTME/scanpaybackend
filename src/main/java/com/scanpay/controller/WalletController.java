package com.scanpay.controller;

import com.scanpay.dto.response.ApiResponse;
import com.scanpay.dto.response.WalletResponse;
import com.scanpay.entity.User;
import com.scanpay.service.WalletService;
import com.scanpay.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/balance")
    public ResponseEntity<ApiResponse<WalletResponse>> getBalance(@CurrentUser User user) {
        WalletResponse response = walletService.getWalletBalance(user.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}