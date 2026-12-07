package com.mypay.loan_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "interest_rate_configs", indexes = {
        @Index(name = "idx_rate_amount", columnList = "min_amount, max_amount"),
        @Index(name = "idx_rate_active", columnList = "is_active")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterestRateConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(name = "tier_name", nullable = false)
    String tierName; // VD: "Gói vay tiêu dùng Dưới 50 Triệu"

    @Column(name = "min_amount", nullable = false)
    BigDecimal minAmount;

    @Column(name = "max_amount", nullable = false)
    BigDecimal maxAmount;

    @Column(name = "min_term_months", nullable = false)
    Integer minTermMonths;

    @Column(name = "max_term_months", nullable = false)
    Integer maxTermMonths;

    @Column(name = "interest_rate", nullable = false)
    BigDecimal interestRate; // Lãi suất %/năm

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    Boolean isActive = true;

    @Column(name = "created_at")
    @Builder.Default
    LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    LocalDateTime updatedAt;
}