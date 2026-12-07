package com.mypay.payment_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_tx_customer_wallet", columnList = "customer_wallet_id"),
        @Index(name = "idx_tx_created_at", columnList = "created_at"),
        @Index(name = "idx_tx_type_status_created", columnList = "transaction_type, status, created_at")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(name = "reference_id")
    String referenceId; // Chứa mã khoản vay (Loan ID)

    @Column(name = "system_account_id")
    String systemAccountId; // FK: ID của quỹ công ty bị trừ tiền (nếu có)

    @Column(name = "customer_wallet_id")
    String customerWalletId; // Ví của khách hàng được cộng/trừ

    @Column(nullable = false)
    BigDecimal amount; // Số tiền giao dịch chính

    @Column(name = "fee_amount")
    @Builder.Default
    BigDecimal feeAmount = BigDecimal.ZERO; // Phí giao dịch

    @Column(name = "transaction_type", nullable = false)
    String transactionType; // LOAN_DISBURSEMENT

    @Column(nullable = false)
    String status; // PENDING, SUCCESS, FAILED

    @Column(columnDefinition = "TEXT")
    String message;

    @Column(name = "created_at")
    @Builder.Default
    LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "post_balance")
    BigDecimal postBalance;

    @Column(name = "pre_balance")
    BigDecimal preBalance;
}