package com.mypay.loan_service.repositories;

import com.mypay.loan_service.entities.ValuationReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ValuationReportRepository extends JpaRepository<ValuationReport, String> {
    ValuationReport findByLoanApplicationId(String applicationId);
    Page<ValuationReport> findAll(Pageable pageable);

    @Query("SELECT COUNT(v) FROM ValuationReport v WHERE (v.appraiserId = :employeeId OR v.appraiserName = :employeeId) AND v.createdAt >= :startDate AND v.createdAt <= :endDate")
    long countByEmployeeAndPeriod(@Param("employeeId") String employeeId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(v) FROM ValuationReport v WHERE v.appraiserId = :employeeId OR v.appraiserName = :employeeId")
    long countByEmployeeTotal(@Param("employeeId") String employeeId);

    @Query("SELECT COUNT(v) FROM ValuationReport v WHERE v.creditScore >= :minScore AND v.creditScore <= :maxScore")
    long countByCreditScoreRange(@Param("minScore") int minScore, @Param("maxScore") int maxScore);
}
