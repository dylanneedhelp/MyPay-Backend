package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewResponse {
    private DashboardSummaryResponse summary;
    private List<ChartDataResponse> userGrowth;
    private NplDistributionResponse nplDistribution;
    private List<RevenueTrendResponse> revenueTrend;
}
