package com.scanpay.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service
@Slf4j
public class MobileMoneyService {

    @Value("${mtn.momo.api-key:test_key}")
    private String mtnApiKey;

    @Value("${airtel.money.api-key:test_key}")
    private String airtelApiKey;

    public PaymentResult processAirtimePurchase(String provider, String phoneNumber, BigDecimal amount) {
        log.info("Processing {} airtime purchase for {} amount UGX {}", provider, phoneNumber, amount);

        // Validate Uganda phone number
        String formattedPhone = formatUgandaPhoneNumber(phoneNumber);

        // In production, integrate with actual MTN/Airtel APIs
        // For now, simulate successful payment
        try {
            // Simulate API call delay
            Thread.sleep(1000);

            return PaymentResult.success("REF_" + System.currentTimeMillis());
        } catch (Exception e) {
            return PaymentResult.failure("Payment processing failed: " + e.getMessage());
        }
    }

    public PaymentResult processBillPayment(String billerCode, String accountNumber, BigDecimal amount) {
        log.info("Processing bill payment for {} account {} amount UGX {}", billerCode, accountNumber, amount);

        try {
            Thread.sleep(1000);
            return PaymentResult.success("BILL_REF_" + System.currentTimeMillis());
        } catch (Exception e) {
            return PaymentResult.failure("Bill payment failed: " + e.getMessage());
        }
    }

    private String formatUgandaPhoneNumber(String phoneNumber) {
        // Remove spaces and special chars
        String cleaned = phoneNumber.replaceAll("[\\s\\-+]", "");

        // Convert 07XXXXXXX to 2567XXXXXXX
        if (cleaned.startsWith("0")) {
            return "256" + cleaned.substring(1);
        }

        // Ensure starts with 256
        if (!cleaned.startsWith("256")) {
            return "256" + cleaned;
        }

        return cleaned;
    }

    public record PaymentResult(boolean success, String reference, String message) {
        public static PaymentResult success(String reference) {
            return new PaymentResult(true, reference, "Payment successful");
        }
        public static PaymentResult failure(String message) {
            return new PaymentResult(false, null, message);
        }
    }
}