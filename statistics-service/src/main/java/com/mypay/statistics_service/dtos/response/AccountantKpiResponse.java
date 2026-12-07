package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountantKpiResponse {
    private String employeeId;
    private String period; // DAY, WEEK, MONTH, YEAR
    private KpiMetricItem todayDisbursements; // Lệnh giải ngân đã xử lý trong kỳ
    private KpiMetricItem loanFundBalance;    // Số dư quỹ cho vay (LOAN_FUND)
    private KpiMetricItem pendingDisbursement;// Hợp đồng đã ký chờ giải ngân tiền (SIGNED)
    private KpiMetricItem totalDisbursed;     // Tổng số lệnh giải ngân đã hoàn tất
    private String fundStatus;                // SAFE, WARNING, DANGER

    private java.util.List<CashflowTrendDto> cashflowTrend; // Biểu đồ cột dòng tiền 7 ngày 100% DB
}
