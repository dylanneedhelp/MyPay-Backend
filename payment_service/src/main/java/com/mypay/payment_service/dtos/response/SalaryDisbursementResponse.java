package com.mypay.payment_service.dtos.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SalaryDisbursementResponse {
    String transactionId;
    String referenceId;
    String transactionType;
    String status;
    BigDecimal amount;
    BigDecimal preBalance;
    BigDecimal postBalance;
    LocalDateTime createdAt;
    String message;
}
