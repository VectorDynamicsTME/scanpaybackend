package com.scanpay.utils;

public final class PhoneNumberUtils {

    private PhoneNumberUtils() {
        // Prevent object creation
    }

    public static String normalizeUgandanNumber(
            String phoneNumber) {

        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Phone number is required"
            );
        }

        String number = phoneNumber.replaceAll(
                "[\\s()-]", ""
        );

        if (number.matches("0[0-9]{9}")) {
            number = "+256" + number.substring(1);

        } else if (number.matches("256[0-9]{9}")) {
            number = "+" + number;
        }

        if (!isValidUgandanNumber(number)) {
            throw new IllegalArgumentException(
                    "Invalid Ugandan phone number"
            );
        }

        return number;
    }

    public static boolean isValidUgandanNumber(
            String phoneNumber) {

        return phoneNumber != null
                && phoneNumber.matches("\\+256[0-9]{9}");
    }
}