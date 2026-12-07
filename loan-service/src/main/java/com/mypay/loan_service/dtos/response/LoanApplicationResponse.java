package com.mypay.loan_service.dtos.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoanApplicationResponse implements Serializable {
    String id;
    String accountName;
    BigDecimal requestedAmount;
    Integer termMonths;
    String purpose;
    String status;
    String rejectReason;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    BigDecimal monthlyIncome;
    String occupation;
    String referenceName;
    String referencePhone;
    String incomeProofUrl;
    String approverName;
    String interestMethod;
}
