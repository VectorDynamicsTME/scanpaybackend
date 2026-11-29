package com.scanpay.controller;

import com.scanpay.dto.request.AirtimeRequest;
import com.scanpay.dto.request.PaymentRequest;
import com.scanpay.dto.response.ApiResponse;
import com.scanpay.dto.response.TransactionResponse;
import com.scanpay.entity.User;
import com.scanpay.service.PaymentService;
import com.scanpay.service.TransactionService;
import com.scanpay.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@ConditionalOnProperty(
        prefix = "scanpay.features",
        name = "payments-enabled",
        havingValue = "true"
)


@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final TransactionService transactionService;

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<TransactionResponse>> sendMoney(
            @CurrentUser User user,
            @Valid @RequestBody PaymentRequest request) {
        TransactionResponse response = paymentService.sendMoney(user.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("Money sent successfully", response));
    }

    @PostMapping("/airtime")
    public ResponseEntity<ApiResponse<TransactionResponse>> buyAirtime(
            @CurrentUser User user,
            @Valid @RequestBody AirtimeRequest request) {

        TransactionResponse response =
                paymentService.buyAirtime(user.getId(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Airtime request processed",
                        response
                )
        );
    }


    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionHistory(
            @CurrentUser User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<TransactionResponse> transactions = transactionService.getUserTransactions(user.getId(), page, size);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }
}