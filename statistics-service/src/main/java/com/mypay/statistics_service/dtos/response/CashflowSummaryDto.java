package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashflowSummaryDto {
    private BigDecimal loanFundBalance;
    private BigDecimal revenueAccountBalance;
    private String fundStatus;
    private BigDecimal totalDisbursed;
    private BigDecimal totalRepaid;
}
