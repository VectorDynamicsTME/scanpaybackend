package com.scanpay.service;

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
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final MobileMoneyService mobileMoneyService;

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

    @Transactional
    public TransactionResponse buyAirtime(Long userId, String provider, String phoneNumber, BigDecimal amount) {
        log.info("Buying {} airtime for {} amount UGX {}", provider, phoneNumber, amount);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        // Process with mobile money provider
        var result = mobileMoneyService.processAirtimePurchase(provider, phoneNumber, amount);

        if (!result.success()) {
            throw new RuntimeException(result.message());
        }

        wallet.debit(amount);
        walletRepository.save(wallet);

        Transaction transaction = Transaction.builder()
                .user(user)
                .type("AIRTIME")
                .amount(amount)
                .currency("UGX")
                .recipient(phoneNumber)
                .description(provider + " airtime purchase")
                .provider(provider)
                .externalReference(result.reference())
                .status("COMPLETED")
                .build();

        transactionRepository.save(transaction);

        return TransactionResponse.builder()
                .success(true)
                .transactionId(transaction.getTransactionId())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .status(transaction.getStatus())
                .build();
    }
}