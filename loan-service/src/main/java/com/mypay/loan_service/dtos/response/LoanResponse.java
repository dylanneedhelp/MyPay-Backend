package com.mypay.loan_service.dtos.response;

import com.mypay.loan_service.entities.LoanApplication;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoanResponse {
    String loanId;
    String accountName;
    BigDecimal principalAmount;
    BigDecimal interestRate;
    BigDecimal outstandingPrincipal;
    Integer debtGroup;
    String status;
    LocalDateTime disbursedAt;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    String disburserName;
    String interestMethod;
}
