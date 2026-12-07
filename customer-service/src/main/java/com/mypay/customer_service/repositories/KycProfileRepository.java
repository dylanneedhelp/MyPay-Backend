package com.mypay.customer_service.repositories;

import com.mypay.customer_service.entities.KycProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface KycProfileRepository extends JpaRepository<KycProfile,String> {
    Optional<KycProfile> findByCustomerId(String customerId);
    Page<KycProfile> findAllByStatus(String status, Pageable pageable);
    @Override
    @EntityGraph(attributePaths = "customer")
    Optional<KycProfile> findById(String id);

    long countByStatus(String status);

    @Query("SELECT COUNT(k) FROM KycProfile k WHERE (k.reviewedBy = :employeeId OR k.reviewerName = :employeeId) AND k.verifiedAt >= :startDate AND k.verifiedAt < :endDate")
    long countReviewedByEmployeeAndPeriod(@Param("employeeId") String employeeId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(k) FROM KycProfile k WHERE k.reviewedBy = :employeeId OR k.reviewerName = :employeeId")
    long countReviewedByEmployeeTotal(@Param("employeeId") String employeeId);
}

