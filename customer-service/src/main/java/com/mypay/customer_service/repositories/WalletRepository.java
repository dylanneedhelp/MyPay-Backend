package com.mypay.customer_service.repositories;


import com.mypay.customer_service.entities.KycProfile;
import com.mypay.customer_service.entities.Wallet;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, String> {
    Optional<Wallet> findByCustomerId(String customerId);

    @Override
    @EntityGraph(attributePaths = "customer")
    Optional<Wallet> findById(String id);

    @Modifying
    @Transactional
    @Query("UPDATE Wallet w SET w.balance = w.balance - :amount WHERE w.id = :walletId AND w.balance >= :amount")
    int deductBalanceSafely(String walletId, BigDecimal amount);

    @Modifying
    @Transactional
    @Query("UPDATE Wallet w SET w.balance = w.balance + :amount WHERE w.id = :walletId")
    int addBalanceSafely(String walletId, BigDecimal amount);

    @Modifying
    @Transactional
    @Query("UPDATE Wallet w SET w.balance = w.balance - :amount, w.frozenBalance = w.frozenBalance + :amount WHERE w.id = :walletId AND w.balance >= :amount")
    int freezeBalanceSafely(String walletId, BigDecimal amount);
}