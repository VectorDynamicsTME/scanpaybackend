package com.scanpay.dto.request;

import com.scanpay.enums.AirtimeRecipientType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AirtimeRequest {

    @NotNull
    private AirtimeRecipientType recipientType;

    private String phoneNumber;

    @NotNull
    @Positive
    private BigDecimal amount;
}