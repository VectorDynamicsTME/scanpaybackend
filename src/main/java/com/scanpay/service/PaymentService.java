package com.scanpay.service;

import com.scanpay.dto.request.AirtimeRequest;
import com.scanpay.dto.request.PaymentRequest;
import com.scanpay.dto.response.TransactionResponse;
import com.scanpay.entity.Transaction;
import com.scanpay.entity.User;
import com.scanpay.entity.Wallet;
import com.scanpay.repository.TransactionRepository;
import com.scanpay.repository.UserRepository;
import com.scanpay.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.scanpay.dto.request.AirtimeRequest;
import com.scanpay.enums.MobileNetwork;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final MobileMoneyService mobileMoneyService;
    private final AirtimeRecipientResolver airtimeRecipientResolver;
    private final MobileNetworkDetectionService networkDetectionService;


    @Transactional
    public TransactionResponse sendMoney(Long userId, PaymentRequest request) {
        log.info("Sending money from user {} to {}", userId, request.getRecipient());

        User sender = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));

        Wallet senderWallet = walletRepository.findByUser(sender)
                .orElseThrow(() -> new RuntimeException("Sender wallet not found"));

        // Check balance
        if (senderWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        // Find recipient by phone number
        User recipient = userRepository.findByPhoneNumber(request.getRecipient())
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        Wallet recipientWallet = walletRepository.findByUser(recipient)
                .orElseThrow(() -> new RuntimeException("Recipient wallet not found"));

        // Process transaction
        senderWallet.debit(request.getAmount());
        recipientWallet.credit(request.getAmount());

        walletRepository.save(senderWallet);
        walletRepository.save(recipientWallet);

        // Create transaction record
        Transaction transaction = Transaction.builder()
                .user(sender)
                .type("TRANSFER")
                .amount(request.getAmount())
                .currency("UGX")
                .recipient(request.getRecipient())
                .recipientName(recipient.getFullName())
                .description(request.getDescription())
                .status("COMPLETED")
                .build();

        transactionRepository.save(transaction);

        return TransactionResponse.builder()
                .success(true)
                .transactionId(transaction.getTransactionId())
                .amount(transaction.getAmount())
                .recipient(transaction.getRecipient())
                .recipientName(transaction.getRecipientName())
                .status(transaction.getStatus())
                .build();
    }



    public TransactionResponse buyAirtime(
            Long userId,
            AirtimeRequest request) {

        // 1. Find the authenticated user
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // 2. Determine the recipient phone number
        String phoneNumber = airtimeRecipientResolver.resolve(
                user.getPhoneNumber(),
                request
        );

        // 3. Automatically detect the mobile network
        MobileNetwork network =
                networkDetectionService.detectNetwork(phoneNumber);

        if (network == MobileNetwork.UNKNOWN) {
            throw new IllegalArgumentException(
                    "Unable to determine mobile network"
            );
        }

        // 4. Get the airtime amount
        BigDecimal amount = request.getAmount();

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Airtime amount must be greater than zero"
            );
        }

        log.info(
                "Airtime request by user {}: network {}, recipient {}, amount UGX {}",
                userId,
                network,
                phoneNumber,
                amount
        );

        // 5. Find the user's wallet
        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() ->
                        new RuntimeException("Wallet not found"));

        // 6. Check the available balance
        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient wallet balance"
            );
        }

        // 7. Payment execution will be added after
        // implementing:
        // - Idempotency
        // - Atomic wallet reservation
        // - Provider confirmation
        // - Failure reconciliation

        throw new UnsupportedOperationException(
                "Airtime purchase execution is not yet configured"
        );
    }

}