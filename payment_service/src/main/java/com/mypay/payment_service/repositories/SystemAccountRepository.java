package com.mypay.payment_service.repositories;

import com.mypay.payment_service.entities.SystemAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

public interface SystemAccountRepository extends JpaRepository<SystemAccount,String> {
    SystemAccount findByAccountCode(String code);

    @Modifying
    @Transactional
    @Query("UPDATE SystemAccount s SET s.balance = s.balance - :amount WHERE s.id = :accountId AND s.balance >= :amount")
    int deductFundSafely(String accountId, BigDecimal amount);

    @Modifying
    @Transactional
    @Query("UPDATE SystemAccount s SET s.balance = s.balance + :amount WHERE s.id = :accountId")
    int addFundSafely(String accountId, BigDecimal amount);
}
