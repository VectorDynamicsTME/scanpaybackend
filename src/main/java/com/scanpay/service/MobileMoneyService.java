package com.scanpay.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service
@Slf4j
public class MobileMoneyService {

    @Value("${MTN_API_KEY:}")
    private String mtnApiKey;

    @Value(" ${AIRTEL_API_KEY:}")
    private String airtelApiKey;

    public PaymentResult processAirtimePurchase(
            String provider,
            String phoneNumber,
            BigDecimal amount) {

        return PaymentResult.failure(
                "Airtime integration is not enabled"
        );
    }

    public PaymentResult processBillPayment(
            String billerCode,
            String accountNumber,
            BigDecimal amount) {

        return PaymentResult.failure(
                "Bill payment integration is not enabled"
        );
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