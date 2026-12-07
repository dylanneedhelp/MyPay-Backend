package com.mypay.employee_service.dtos.response;

import com.mypay.employee_service.dtos.client.CustomerProfile360Dto;
import com.mypay.employee_service.dtos.client.LoanDetailDto;
import com.mypay.employee_service.dtos.client.UserAccountDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Customer360Response {
    private UserAccountDto account;
    private CustomerProfile360Dto profile;
    private List<LoanDetailDto> loans;

    // Aggregated financial metrics
    private int totalLoans;
    private int activeLoans;
    private BigDecimal totalDisbursed;
    private BigDecimal totalOutstanding;
    private Integer worstDebtGroup; // 1 to 5
}
