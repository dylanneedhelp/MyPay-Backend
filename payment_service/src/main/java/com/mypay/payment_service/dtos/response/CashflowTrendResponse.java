package com.mypay.payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashflowTrendResponse {
    private String day;        // T2, T3, T4, T5, T6, T7, CN
    private String date;       // yyyy-MM-dd
    private BigDecimal disburse; // Số tiền giải ngân ra trong ngày (LOAN_DISBURSEMENT)
    private BigDecimal repay;    // Số tiền thu hồi nợ về trong ngày (LOAN_REPAYMENT)
}
