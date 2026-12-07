package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// CODE MỚI THÊM: Entity quản lý lịch sử chi trả lương
@Entity
@Table(name = "salary_payment_histories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryPaymentHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payroll_id", nullable = false)
    private Payroll payroll;

    @Column(name = "accountant_id", nullable = false)
    private String accountantId;

    @Column(name = "paid_amount", nullable = false)
    private BigDecimal paidAmount;

    @Column(name = "payment_date", nullable = false)
    private LocalDateTime paymentDate;

    @Column(name = "payment_method", nullable = false)
    private String paymentMethod; // BANK_TRANSFER, CASH

    @Column(name = "transaction_reference")
    private String transactionReference;

    @Column(name = "company_bank_source")
    private String companyBankSource; // Tài khoản nguồn của công ty MyPay

    @Column(name = "recipient_bank_name")
    private String recipientBankName; // Ngân hàng nhân viên nhận lương

    @Column(name = "recipient_account_number")
    private String recipientAccountNumber; // Số tài khoản nhân viên

    @Column(name = "recipient_account_name")
    private String recipientAccountName; // Tên chủ tài khoản nhân viên
}
