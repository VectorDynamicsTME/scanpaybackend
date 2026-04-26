package com.scanpay.repository;

import com.scanpay.entity.User;
import com.scanpay.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByUser(User user);

    Optional<Wallet> findByWalletId(String walletId);

    Optional<Wallet> findByUser_PhoneNumber(String phoneNumber);

    // Update balance atomically (thread-safe)
    @Modifying
    @Transactional
    @Query("UPDATE Wallet w SET w.balance = w.balance + :amount WHERE w.user.id = :userId")
    int addBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Modifying
    @Transactional
    @Query("UPDATE Wallet w SET w.balance = w.balance - :amount WHERE w.user.id = :userId AND w.balance >= :amount")
    int deductBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);
}