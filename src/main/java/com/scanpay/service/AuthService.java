package com.scanpay.service;

import com.scanpay.dto.request.LoginRequest;
import com.scanpay.dto.request.RegisterRequest;
import com.scanpay.dto.response.AuthResponse;
import com.scanpay.entity.User;
import com.scanpay.entity.Wallet;
import com.scanpay.repository.UserRepository;
import com.scanpay.repository.WalletRepository;
import com.scanpay.security.JwtTokenProvider;
import com.scanpay.utils.PasswordUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final JwtTokenProvider tokenProvider;
    private final RedisTemplate<String, String> redisTemplate;
    private final JavaMailSender mailSender;

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int LOCKOUT_DURATION_MINUTES = 30;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering user: {}", request.getPhoneNumber());

        // Validate input
        validateRegistrationRequest(request);

        // Check if user exists
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new RuntimeException("Phone number already registered");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // Create user
        User user = User.builder()
                .username(request.getUsername())
                .phoneNumber(formatPhoneNumber(request.getPhoneNumber()))
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(PasswordUtils.hashPassword(request.getPassword()))
                .role("USER")
                .status("ACTIVE")
                .kycVerified(false)
                .build();

        User savedUser = userRepository.save(user);

        // Create wallet
        Wallet wallet = Wallet.builder()
                .user(savedUser)
                .balance(BigDecimal.ZERO)
                .currency("UGX")
                .isActive(true)
                .build();
        walletRepository.save(wallet);

        // Send welcome email
        sendWelcomeEmail(savedUser);

        // Generate OTP for phone verification (optional)
        String otp = PasswordUtils.generateOtp();
        redisTemplate.opsForValue().set("otp:" + savedUser.getPhoneNumber(), otp, 5, TimeUnit.MINUTES);

        // Generate token
        String token = tokenProvider.generateToken(savedUser.getPhoneNumber(), savedUser.getId());
        String refreshToken = tokenProvider.generateRefreshToken(savedUser.getPhoneNumber(), savedUser.getId());

        return AuthResponse.builder()
                .success(true)
                .message("Registration successful. Please verify your phone number with OTP: " + otp)
                .token(token)
                .refreshToken(refreshToken)
                .userId(savedUser.getId())
                .username(savedUser.getUsername())
                .fullName(savedUser.getFullName())
                .phoneNumber(savedUser.getPhoneNumber())
                .email(savedUser.getEmail())
                .walletBalance(wallet.getBalance())
                .kycVerified(false)
                .build();
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt: {}", request.getUsername());

        // Check if account is locked
        String lockKey = "lock:" + request.getUsername();
        if (Boolean.TRUE.equals(redisTemplate.hasKey(lockKey))) {
            throw new RuntimeException("Account locked. Try again later.");
        }

        // Find user
        User user = userRepository.findByPhoneNumber(request.getUsername())
                .orElseGet(() -> userRepository.findByEmail(request.getUsername()).orElse(null));

        if (user == null) {
            recordFailedAttempt(request.getUsername());
            throw new RuntimeException("Invalid credentials");
        }

        // Verify password
        if (!PasswordUtils.verifyPassword(request.getPassword(), user.getPassword())) {
            recordFailedAttempt(request.getUsername());
            throw new RuntimeException("Invalid credentials");
        }

        // Reset failed attempts on success
        resetFailedAttempts(request.getUsername());

        // Check account status
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new RuntimeException("Account is " + user.getStatus());
        }

        // Update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        // Get wallet
        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        // Generate tokens
        String token = tokenProvider.generateToken(user.getPhoneNumber(), user.getId());
        String refreshToken = tokenProvider.generateRefreshToken(user.getPhoneNumber(), user.getId());

        return AuthResponse.builder()
                .success(true)
                .message("Login successful")
                .token(token)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .walletBalance(wallet.getBalance())
                .kycVerified(user.isKycVerified())
                .build();
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!tokenProvider.validateToken(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }

        String phoneNumber = tokenProvider.getPhoneNumberFromToken(refreshToken);
        Long userId = tokenProvider.getUserIdFromToken(refreshToken);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        String newToken = tokenProvider.generateToken(phoneNumber, userId);

        return AuthResponse.builder()
                .success(true)
                .message("Token refreshed")
                .token(newToken)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .walletBalance(wallet.getBalance())
                .kycVerified(user.isKycVerified())
                .build();
    }

    public void verifyOtp(String phoneNumber, String otp) {
        String storedOtp = redisTemplate.opsForValue().get("otp:" + phoneNumber);

        if (storedOtp == null) {
            throw new RuntimeException("OTP expired or not found");
        }

        if (!storedOtp.equals(otp)) {
            throw new RuntimeException("Invalid OTP");
        }

        // Mark phone as verified
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setKycVerified(true);
        userRepository.save(user);

        // Clean up OTP
        redisTemplate.delete("otp:" + phoneNumber);
    }

    public void resendOtp(String phoneNumber) {
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String otp = PasswordUtils.generateOtp();
        redisTemplate.opsForValue().set("otp:" + phoneNumber, otp, 5, TimeUnit.MINUTES);

        // Send OTP via SMS (implement SMS provider)
        log.info("OTP for {}: {}", phoneNumber, otp);
    }

    private void validateRegistrationRequest(RegisterRequest request) {
        if (!isValidUgandaPhoneNumber(request.getPhoneNumber())) {
            throw new RuntimeException("Invalid Uganda phone number format");
        }

        if (!isValidEmail(request.getEmail())) {
            throw new RuntimeException("Invalid email format");
        }

        if (request.getPassword().length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters");
        }
    }

    private boolean isValidUgandaPhoneNumber(String phoneNumber) {
        String cleaned = phoneNumber.replaceAll("[\\s\\-+]", "");
        return cleaned.matches("^256[0-9]{9}$") || cleaned.matches("^0[0-9]{9}$");
    }

    private boolean isValidEmail(String email) {
        return email != null && email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    private String formatPhoneNumber(String phoneNumber) {
        String cleaned = phoneNumber.replaceAll("[\\s\\-+]", "");
        if (cleaned.startsWith("0")) {
            return "256" + cleaned.substring(1);
        }
        if (!cleaned.startsWith("256")) {
            return "256" + cleaned;
        }
        return cleaned;
    }

    private void recordFailedAttempt(String username) {
        String attemptsKey = "attempts:" + username;
        String attempts = redisTemplate.opsForValue().get(attemptsKey);

        int attemptCount = attempts == null ? 1 : Integer.parseInt(attempts) + 1;

        if (attemptCount >= MAX_LOGIN_ATTEMPTS) {
            String lockKey = "lock:" + username;
            redisTemplate.opsForValue().set(lockKey, "locked", LOCKOUT_DURATION_MINUTES, TimeUnit.MINUTES);
            redisTemplate.delete(attemptsKey);
            log.warn("Account locked for {} due to too many failed attempts", username);
        } else {
            redisTemplate.opsForValue().set(attemptsKey, String.valueOf(attemptCount), 15, TimeUnit.MINUTES);
        }
    }

    private void resetFailedAttempts(String username) {
        redisTemplate.delete("attempts:" + username);
    }

    private void sendWelcomeEmail(User user) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(user.getEmail());
            message.setSubject("Welcome to ScanPay!");
            message.setText(String.format(
                    "Dear %s,\n\n" +
                            "Welcome to ScanPay - Uganda's leading mobile payment solution!\n\n" +
                            "You can now send money, buy airtime, pay bills, and more.\n\n" +
                            "Get started by adding money to your wallet.\n\n" +
                            "Thank you for choosing ScanPay!\n\n" +
                            "Best regards,\n" +
                            "The ScanPay Team",
                    user.getFullName()
            ));
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Failed to send welcome email: {}", e.getMessage());
        }
    }
}