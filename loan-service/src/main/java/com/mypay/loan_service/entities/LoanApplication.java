package com.mypay.loan_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan_applications", indexes = {
        @Index(name = "idx_loanapp_account_id", columnList = "account_id"),
        @Index(name = "idx_loanapp_status", columnList = "status"),
        @Index(name = "idx_loanapp_amount", columnList = "requested_amount")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(name = "account_id", nullable = false)
    String accountId;

    @Column(name = "requested_amount", nullable = false)
    BigDecimal requestedAmount;

    @Column(name = "term_months", nullable = false)
    Integer termMonths;

    @Column(columnDefinition = "TEXT")
    String purpose;

    @Column(nullable = false)
    String status;

    @Column(name = "rejection_reason", columnDefinition = "TEXT",nullable = true)
    String rejectionReason;

    @Column(name = "created_at")
    @Builder.Default
    LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    LocalDateTime updatedAt;

    @Column(name = "monthly_income")
    BigDecimal monthlyIncome;

    @Column(name = "occupation")
    String occupation;

    @Column(name = "reference_name")
    String referenceName;

    @Column(name = "reference_phone")
    String referencePhone;

    @Column(name = "income_proof_url")
    String incomeProofUrl;

    @Column(name = "approved_by")
    String approvedBy;

    @Column(name = "approver_name")
    String approverName;

    @Column(name = "interest_method", length = 30)
    @Builder.Default
    String interestMethod = "REDUCING_BALANCE"; // REDUCING_BALANCE, FLAT_RATE
}