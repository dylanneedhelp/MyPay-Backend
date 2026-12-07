package com.mypay.payment_service.repositories;

import com.mypay.payment_service.entities.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface TransactionRepository extends JpaRepository<Transaction, String>, JpaSpecificationExecutor<Transaction> {
    Page<Transaction> findByCustomerWalletIdOrderByCreatedAtDesc(String customerWalletId, Pageable pageable);
    Page<Transaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT COUNT(t) FROM Transaction t")
    long countAllTransactions();

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.transactionType = :type AND t.status = 'SUCCESS'")
    BigDecimal sumAmountByTypeAndSuccess(@Param("type") String type);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.transactionType = :type AND t.status = 'SUCCESS' AND t.createdAt >= :startDate AND t.createdAt < :endDate")
    BigDecimal sumAmountByTypeAndSuccessAndPeriod(@Param("type") String type, @Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT COALESCE(SUM(t.feeAmount), 0) FROM Transaction t WHERE t.status = 'SUCCESS'")
    BigDecimal sumTotalFeeRevenue();

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.customerWalletId = :walletId " +
           "AND t.transactionType = :type " +
           "AND t.status = 'SUCCESS' " +
           "AND t.createdAt >= :since")
    BigDecimal sumAmountByWalletIdAndTypeAndSuccessSince(
            @Param("walletId") String walletId,
            @Param("type") String type,
            @Param("since") java.time.LocalDateTime since);

    java.util.List<Transaction> findByCreatedAtAfterOrderByCreatedAtAsc(java.time.LocalDateTime since);
}