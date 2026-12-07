package com.mypay.loan_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "loans", indexes = {
        @Index(name = "idx_loan_account_id", columnList = "account_id"),
        @Index(name = "idx_loan_status_updated", columnList = "status, updated_at")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Loan {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    LoanApplication application;

    @Column(name = "account_id", nullable = false)
    String accountId;

    @Column(name = "principal_amount", nullable = false)
    BigDecimal principalAmount;

    @Column(name = "interest_rate", nullable = false)
    BigDecimal interestRate; // Lãi suất % / năm

    @Column(name = "outstanding_principal", nullable = false)
    BigDecimal outstandingPrincipal; // Dư nợ gốc hiện tại

    @Column(name = "debt_group", nullable = false)
    @Builder.Default
    Integer debtGroup = 1; // 1: Đủ tiêu chuẩn, 2: Cần chú ý, 3: Dưới tiêu chuẩn, 4: Nghi ngờ, 5: Mất vốn

    @Column(nullable = false)
    String status; // ACTIVE, CLOSED, DEFAULTED

    @Column(name = "disbursed_at")
    LocalDateTime disbursedAt;

    @Column(name = "created_at", updatable = false) // updatable = false để không bị ghi đè lúc update
    LocalDateTime createdAt;

    @Column(name = "updated_at")
    LocalDateTime updatedAt;

    @Column(name = "disbursed_by")
    String disbursedBy;

    @Column(name = "disburser_name")
    String disburserName;

    @Column(name = "interest_method", length = 30)
    @Builder.Default
    String interestMethod = "REDUCING_BALANCE"; // REDUCING_BALANCE, FLAT_RATE
}