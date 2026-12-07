package com.mypay.payment_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;

@Entity
@Table(name = "system_accounts")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(name = "account_code", unique = true, nullable = false)
    String accountCode; // Ví dụ: LOAN_FUND (Quỹ cho vay), REVENUE_ACCOUNT (Tài khoản doanh thu)

    @Column(name = "account_name", nullable = false)
    String accountName;

    @Column(nullable = false)
    BigDecimal balance; // Số dư của quỹ

    @Column(nullable = false)
    @Builder.Default
    String currency = "VND";
}