package com.mypay.loan_service.repositories;

import com.mypay.loan_service.entities.InterestRateConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InterestRateConfigRepository extends JpaRepository<InterestRateConfig, String> {
    List<InterestRateConfig> findAllByIsActiveTrue();

    // Tự động tìm mốc lãi suất phù hợp
    @Query("SELECT i FROM InterestRateConfig i WHERE i.isActive = true " +
            "AND :amount >= i.minAmount AND :amount <= i.maxAmount " +
            "AND :term >= i.minTermMonths AND :term <= i.maxTermMonths")
    Optional<InterestRateConfig> findApplicableRate(@Param("amount") BigDecimal amount, @Param("term") Integer term);
}