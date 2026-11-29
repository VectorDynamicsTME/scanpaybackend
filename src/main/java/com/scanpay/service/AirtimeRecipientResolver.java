package com.scanpay.service;

import com.scanpay.dto.request.AirtimeRequest;
import com.scanpay.utils.PhoneNumberUtils;
import org.springframework.stereotype.Service;

@Service
public class AirtimeRecipientResolver {

    public String resolve(
            String registeredPhoneNumber,
            AirtimeRequest request) {

        if (request.getRecipientType() == null) {
            throw new IllegalArgumentException(
                    "Recipient type is required"
            );
        }

        String phoneNumber = switch (
                request.getRecipientType()) {

            case SELF -> registeredPhoneNumber;

            case OTHER -> request.getPhoneNumber();
        };

        return PhoneNumberUtils
                .normalizeUgandanNumber(phoneNumber);
    }
}