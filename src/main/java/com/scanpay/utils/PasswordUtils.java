package com.scanpay.utils;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

@Component
public class PasswordUtils {

    private static final int BCRYPT_STRENGTH = 12;

    public static String hashPassword(String password) {
        return BCrypt.withDefaults().hashToString(BCRYPT_STRENGTH, password.toCharArray());
    }

    public static boolean verifyPassword(String password, String hashedPassword) {
        return BCrypt.verifyer().verify(password.toCharArray(), hashedPassword).verified;
    }

    public static String generateOtp() {
        return String.format("%06d", (int)(Math.random() * 1000000));
    }
}