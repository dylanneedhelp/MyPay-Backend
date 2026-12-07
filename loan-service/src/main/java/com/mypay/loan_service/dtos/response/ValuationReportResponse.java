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
public class ValuationReportResponse {
    String id;
    LoanApplication loanApplication;
    String appraiserId;
    String appraiserName;
    String valuationMethod;
    BigDecimal estimatedValue;
    BigDecimal approvedAmount;
    BigDecimal appliedInterestRate;
    Integer creditScore;
    String notes;
    LocalDateTime createdAt;
}
