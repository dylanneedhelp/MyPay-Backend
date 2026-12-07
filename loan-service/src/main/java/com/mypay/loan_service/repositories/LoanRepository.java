package com.mypay.loan_service.repositories;

import com.mypay.loan_service.entities.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan,String> {
    List<Loan> findByStatusAndUpdatedAtBefore(String status, LocalDateTime timeLimit);
    Page<Loan> findByStatus(String status, Pageable pageable);
    Page<Loan> findByAccountId(String accountId, Pageable pageable);
    List<Loan> findAllByAccountId(String accountId);
    boolean existsByAccountIdAndStatus(String accountId, String status);
    boolean existsByAccountIdAndStatusIn(String accountId, java.util.Collection<String> statuses);
    java.util.Optional<Loan> findByApplicationId(String applicationId);

    @Query("SELECT COUNT(l) FROM Loan l WHERE (l.disbursedBy = :employeeId OR l.disburserName = :employeeId) AND l.disbursedAt >= :startDate AND l.disbursedAt <= :endDate")
    long countDisbursedByEmployeeAndPeriod(@Param("employeeId") String employeeId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.disbursedBy = :employeeId OR l.disburserName = :employeeId")
    long countDisbursedByEmployeeTotal(@Param("employeeId") String employeeId);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.status = :status")
    long countByStatus(@Param("status") String status);
}
