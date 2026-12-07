package com.mypay.loan_service.dtos.response;

import com.mypay.loan_service.entities.Loan;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RepaymentScheduleResponse {
    String repaymentScheduleResponseId;
    Integer installmentNumber;
    LocalDate dueDate;
    BigDecimal principalDue;
    BigDecimal interestDue;
    BigDecimal penaltyFee = BigDecimal.ZERO;
    String status;
    LocalDateTime paidAt;
}