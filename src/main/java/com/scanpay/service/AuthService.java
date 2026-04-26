package com.scanpay.service;

import com.scanpay.dto.LoginRequest;
import com.scanpay.dto.UserRegistrationRequest;
import com.scanpay.dto.UserResponse;
import com.scanpay.entity.User;
import com.scanpay.entity.enums.UserRole;
import com.scanpay.entity.enums.UserStatus;
import com.scanpay.entity.Wallet;
import com.scanpay.repository.UserRepository;
import com.scanpay.repository.WalletRepository;
import com.scanpay.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

import java.math.BigDecimal;

@Service  // Marks as service layer bean
@RequiredArgsConstructor  // Lombok: creates constructor for final fields
@Slf4j  // Lombok: adds logger
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    /**
     * Register a new user
     * This uses @Transactional - all database operations succeed or rollback together
     */
    @Transactional
    public UserResponse register(UserRegistrationRequest request) {
        log.info("Registering new user with phone: {}", request.getPhoneNumber());

        // 1. Check if user already exists
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new RuntimeException("Phone number already registered");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // 2. Create new user entity
        User user = User.builder()
                .phoneNumber(request.getPhoneNumber())
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))  // Encrypt password
                .role(UserRole.USER)
                .status(UserStatus.ACTIVE)
                .kycVerified(false)
                .build();

        User savedUser = userRepository.save(user);
        log.debug("User saved with ID: {}", savedUser.getId());

        // 3. Create wallet for user
        Wallet wallet = Wallet.builder()
                .user(savedUser)
                .balance(BigDecimal.ZERO)
                .currency("UGX")
                .isActive(true)
                .build();

        walletRepository.save(wallet);
        log.debug("Wallet created for user ID: {}", savedUser.getId());

        // 4. Generate JWT token
        String token = tokenProvider.generateToken(savedUser.getPhoneNumber(), savedUser.getId());

        // 5. Build response
        return UserResponse.builder()
                .id(savedUser.getId())
                .phoneNumber(savedUser.getPhoneNumber())
                .fullName(savedUser.getFullName())
                .email(savedUser.getEmail())
                .role(savedUser.getRole().name())
                .kycVerified(savedUser.isKycVerified())
                .walletBalance(wallet.getBalance())
                .walletCurrency(wallet.getCurrency())
                .token(token)
                .createdAt(savedUser.getCreatedAt())
                .build();
    }

    /**
     * Login user
     */
    @Transactional
    public UserResponse login(LoginRequest request) {
        log.info("Login attempt for: {}", request.getUsername());

        // Find user by phone or email
        User user = userRepository.findByPhoneNumber(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        User userByEmail = userRepository.findByEmail(request.getUsername())
                .orElse(null);

        if (user == null && userByEmail == null) {
            throw new RuntimeException("Invalid credentials");
        }

        User authenticatedUser = user != null ? user : userByEmail;

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), authenticatedUser.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        // Check if user is active
        if (authenticatedUser.getStatus() != UserStatus.ACTIVE) {
            throw new RuntimeException("Account is " + authenticatedUser.getStatus());
        }

        // Update last login time
        authenticatedUser.setLastLogin(LocalDateTime.now());
        userRepository.save(authenticatedUser);

        // Get wallet
        Wallet wallet = walletRepository.findByUser(authenticatedUser)
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        // Generate token
        String token = tokenProvider.generateToken(authenticatedUser.getPhoneNumber(), authenticatedUser.getId());

        return UserResponse.builder()
                .id(authenticatedUser.getId())
                .phoneNumber(authenticatedUser.getPhoneNumber())
                .fullName(authenticatedUser.getFullName())
                .email(authenticatedUser.getEmail())
                .role(authenticatedUser.getRole().name())
                .kycVerified(authenticatedUser.isKycVerified())
                .walletBalance(wallet.getBalance())
                .walletCurrency(wallet.getCurrency())
                .token(token)
                .createdAt(authenticatedUser.getCreatedAt())
                .build();
    }
}