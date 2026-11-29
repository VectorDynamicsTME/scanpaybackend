package com.scanpay.service;

import com.scanpay.enums.MobileNetwork;
import com.scanpay.utils.PhoneNumberUtils;
import org.springframework.stereotype.Service;

@Service
public class MobileNetworkDetectionService {

    public MobileNetwork detectNetwork(String phoneNumber) {

        // Step 1: Normalize and validate
        String normalized =
                PhoneNumberUtils.normalizeUgandanNumber(phoneNumber);

        // Step 2: Extract the first two digits after +256
        String prefix = normalized.substring(4, 6);

        // Step 3: Determine the likely network
        return switch (prefix) {

            case "70", "74", "75" -> MobileNetwork.AIRTEL;

            case "76", "77", "78" -> MobileNetwork.MTN;

            default -> MobileNetwork.UNKNOWN;
        };
    }
}