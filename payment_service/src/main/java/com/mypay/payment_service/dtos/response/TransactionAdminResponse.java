package com.mypay.payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionAdminResponse {
    private String id;
    private String referenceId;       // Mã khoản vay liên kết hoặc mã ví nhận (nếu có)
    private String customerWalletId;  // Mã ví khách hàng
    private String customerName;      // Tên khách hàng
    private String customerPhone;     // SĐT khách hàng
    private String systemAccountId;   // Mã quỹ hệ thống
    private String systemAccountName; // Tên quỹ hệ thống
    private BigDecimal systemAccountBalance; // Số dư hiện tại của quỹ
    private BigDecimal amount;        // Số tiền giao dịch
    private BigDecimal feeAmount;     // Tiền phí / lãi
    private String transactionType;   // LOAN_DISBURSEMENT, LOAN_REPAYMENT, TOP_UP, WITHDRAW, TRANSFER
    private String status;            // SUCCESS, PENDING, FAILED
    private String message;           // Nội dung ghi chú GD
    private BigDecimal preBalance;    // Số dư trước GD
    private BigDecimal postBalance;   // Số dư sau GD
    private LocalDateTime createdAt;  // Thời gian tạo

    // Double-entry audit fields (Đối soát 2 đầu cho Admin & Kế toán)
    private String sourceName;           // Bên chuyển (vd: Tên người gửi, hoặc Quỹ cho vay)
    private String sourceWalletId;       // Mã ví/tài khoản nguồn
    private BigDecimal sourcePreBalance; // Số dư nguồn trước GD
    private BigDecimal sourcePostBalance;// Số dư nguồn sau GD

    private String destinationName;           // Bên nhận (vd: Tên người nhận, hoặc Quỹ thu nợ)
    private String destinationWalletId;       // Mã ví/tài khoản đích
    private BigDecimal destinationPreBalance; // Số dư đích trước GD
    private BigDecimal destinationPostBalance;// Số dư đích sau GD

    // Thông tin ngân hàng liên kết (Dành cho giao dịch TOP_UP / WITHDRAW)
    private String bankName;           // Tên/mã ngân hàng (ví dụ: VCB, MB Bank, Techcombank)
    private String bankAccountNumber;  // Số tài khoản ngân hàng
    private String bankAccountHolder;  // Người đứng tên tài khoản ngân hàng
}
