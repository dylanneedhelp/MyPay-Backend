package com.mypay.employee_service.dtos.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoanDetailDto {
    private String loanId;
    private BigDecimal principalAmount;
    private String status;
    private LocalDateTime disbursedAt;
    private Integer debtGroup;
    private BigDecimal outstandingPrincipal;
    private BigDecimal interestRate;
    private LocalDateTime updatedAt;
    private LocalDateTime createdAt;
    private String disburserName;
}
