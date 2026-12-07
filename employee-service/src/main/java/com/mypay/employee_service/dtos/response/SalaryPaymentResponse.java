package com.mypay.employee_service.dtos.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SalaryPaymentResponse {
    Long id;
    Long payrollId;
    String accountantId;
    BigDecimal paidAmount;
    LocalDateTime paymentDate;
    String paymentMethod;
    String transactionReference;
}
