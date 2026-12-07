package com.mypay.employee_service.dtos.response;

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
public class PayrollOverviewResponse {
    private Integer month;
    private Integer year;
    private long totalEmployees;
    private BigDecimal totalNetSalary;
    private BigDecimal totalGrossSalary;
    private BigDecimal totalKpiBonus;
    private long pendingApprovalCount;
    private long paidCount;
    private List<PayrollResponse> payrolls;

    // Real trend sparklines (Chuỗi lịch sử từ PostgreSQL payrolls)
    private List<Double> netSalaryTrend;
    private List<Double> kpiBonusTrend;
    private List<Double> pendingApprovalTrend;
    private List<Double> paidCountTrend;
}
