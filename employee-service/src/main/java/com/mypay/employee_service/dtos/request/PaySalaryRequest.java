package com.mypay.employee_service.dtos.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaySalaryRequest {
    @Builder.Default
    String paymentMethod = "BANK_TRANSFER"; // BANK_TRANSFER, CASH
    String transactionReference;            // Mã UNC / Mã GD ngân hàng
    String companyBankSource;               // Ví dụ: Vietcombank Doanh Nghiệp - 001100889999
    String recipientBankName;               // Ví dụ: MB Bank, Vietcombank
    String recipientAccountNumber;          // Ví dụ: 038999888999
    String recipientAccountName;            // Ví dụ: NGUYEN VAN A
    String note;                            // Ghi chú thanh toán
}
