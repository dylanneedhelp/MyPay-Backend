package com.mypay.payment_service.dtos.message;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RepaymentSagaMessage {
    String scheduleId; // Kỳ trả nợ đang xử lý
    String loanId;
    String accountId;
    BigDecimal amount; // Tổng số tiền khách trả (Gốc + Lãi + Phạt)
    BigDecimal principalAmount; // Tiền gốc hoàn trả về LOAN_FUND
    BigDecimal interestAmount; // Tiền lãi ghi nhận doanh thu REVENUE_ACCOUNT
    BigDecimal penaltyAmount; // Phí phạt quá hạn (nếu có) ghi nhận doanh thu REVENUE_ACCOUNT

    // Status này dùng để Loan Service biết Payment đã trừ tiền thành công hay thất bại
    String paymentStatus; // "PENDING", "SUCCESS", "FAILED"
    String errorMessage;  // Ghi chú lỗi nếu có (VD: "Số dư không đủ")
}