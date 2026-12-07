package com.mypay.loan_service.dtos.message;

import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DisbursementSagaMessage {
    String loanId;
    String accountId;
    BigDecimal amount;
    String paymentStatus; // "PENDING", "SUCCESS", "FAILED"
    String errorMessage;
}