package com.mypay.payment_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;

@Entity
@Table(name = "fee_configurations")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeConfiguration {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(name = "transaction_type", unique = true, nullable = false)
    String transactionType; // WITHDRAW, TRANSFER, PAY_LOAN...

    @Column(name = "fee_type", nullable = false)
    String feeType; // FIXED (Cố định) hoặc PERCENTAGE (Phần trăm)

    @Column(name = "fee_value", nullable = false)
    BigDecimal feeValue; // Nếu là FIXED thì là 2000, nếu PERCENTAGE thì là 0.05 (5%)
}