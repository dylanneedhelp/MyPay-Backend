package com.mypay.loan_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "valuation_reports", indexes = {
        @Index(name = "idx_valrep_credit_score", columnList = "credit_score"),
        @Index(name = "idx_valrep_appraiser_id", columnList = "appraiser_id")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValuationReport {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    LoanApplication loanApplication;

    @Column(name = "appraiser_id", nullable = false)
    String appraiserId; // Account ID của nhân viên Admin/Thẩm định viên

    @Column(name = "appraiser_name")
    String appraiserName;

    @Column(name = "valuation_method", nullable = false)
    String valuationMethod; // DIRECT_COMPARISON, RESIDUAL_METHOD, INCOME_APPROACH

    @Column(name = "estimated_value", nullable = false)
    BigDecimal estimatedValue; // Giá trị tài sản/dòng tiền ước tính

    @Column(name = "approved_amount", nullable = false)
    BigDecimal approvedAmount; // Hạn mức tín dụng tối đa được cấp

    @Column(name = "applied_interest_rate", nullable = false)
    BigDecimal appliedInterestRate;

    @Column(name = "credit_score")
    Integer creditScore; // Điểm tín dụng (300 - 850) hỗ trợ Approver quyết định duyệt

    @Column(columnDefinition = "TEXT")
    String notes; // Báo cáo chi tiết

    @Column(name = "created_at")
    @Builder.Default
    LocalDateTime createdAt = LocalDateTime.now();
}