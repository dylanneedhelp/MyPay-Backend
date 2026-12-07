package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardSummaryResponse {
    private long totalUsers;
    private long activeLoans;
    private BigDecimal totalDisbursed;
    private BigDecimal revenue;

    private String usersGrowthNote;
    private String activeLoansNote;
    private String disbursedGrowthNote;
    private String revenueGrowthNote;

    // 7-day sparkline real time-series from Elasticsearch
    private java.util.List<Double> usersTrend;
    private java.util.List<Double> activeLoansTrend;
    private java.util.List<Double> disbursedTrend;
    private java.util.List<Double> revenueTrend;
}
