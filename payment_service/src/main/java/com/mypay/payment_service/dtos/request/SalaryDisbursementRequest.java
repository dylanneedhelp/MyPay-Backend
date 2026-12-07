package com.mypay.payment_service.dtos.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SalaryDisbursementRequest {
    Long payrollId;
    String employeeId;
    String employeeName;
    BigDecimal amount;
    int month;
    int year;
    String paymentMethod;          // BANK_TRANSFER, CASH
    String transactionReference;   // Mã giao dịch ngân hàng / Mã UNC ngoài đời
    String companyBankSource;      // Tài khoản VCB doanh nghiệp / Techcombank
    String recipientBankName;      // Ngân hàng thụ hưởng của nhân viên
    String recipientAccountNumber; // Số tài khoản thụ hưởng
    String recipientAccountName;   // Tên chủ tài khoản thụ hưởng
    String accountantId;           // Kế toán thực hiện
    String note;
}
