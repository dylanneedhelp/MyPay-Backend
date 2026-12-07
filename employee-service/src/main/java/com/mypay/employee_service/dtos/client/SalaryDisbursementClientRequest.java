package com.mypay.employee_service.dtos.client;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SalaryDisbursementClientRequest {
    Long payrollId;
    String employeeId;
    String employeeName;
    BigDecimal amount;
    int month;
    int year;
    String paymentMethod;
    String transactionReference;
    String companyBankSource;
    String recipientBankName;
    String recipientAccountNumber;
    String recipientAccountName;
    String accountantId;
    String note;
}
