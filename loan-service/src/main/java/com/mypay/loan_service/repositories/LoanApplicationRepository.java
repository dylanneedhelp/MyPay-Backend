package com.mypay.loan_service.repositories;

import com.mypay.loan_service.entities.LoanApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, String> {
    List<LoanApplication> findAllByAccountId(String accountId);
    List<LoanApplication> findByAccountIdOrderByCreatedAtDesc(String accountId);
    Page<LoanApplication> findAllByStatus(String status, Pageable pageable);
    boolean existsByAccountIdAndStatusIn(String accountId, List<String> statuses);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE (a.approvedBy = :employeeId OR a.approverName = :employeeId) AND a.updatedAt >= :startDate AND a.updatedAt <= :endDate")
    long countDecisionsByEmployeeAndPeriod(@Param("employeeId") String employeeId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE a.approvedBy = :employeeId OR a.approverName = :employeeId")
    long countDecisionsByEmployeeTotal(@Param("employeeId") String employeeId);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE (a.approvedBy = :employeeId OR a.approverName = :employeeId) AND a.status IN ('APPROVED', 'SIGNED', 'ACTIVE', 'CLOSED')")
    long countApprovedByEmployeeTotal(@Param("employeeId") String employeeId);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE (a.approvedBy = :employeeId OR a.approverName = :employeeId) AND a.status = 'REJECTED'")
    long countRejectedByEmployeeTotal(@Param("employeeId") String employeeId);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE a.status = :status")
    long countByStatus(@Param("status") String status);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE a.requestedAmount < :maxAmount")
    long countByRequestedAmountLessThan(@Param("maxAmount") java.math.BigDecimal maxAmount);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE a.requestedAmount >= :minAmount AND a.requestedAmount <= :maxAmount")
    long countByRequestedAmountBetween(@Param("minAmount") java.math.BigDecimal minAmount, @Param("maxAmount") java.math.BigDecimal maxAmount);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE a.requestedAmount > :minAmount")
    long countByRequestedAmountGreaterThan(@Param("minAmount") java.math.BigDecimal minAmount);
}
