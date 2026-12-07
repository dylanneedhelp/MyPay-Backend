package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppraiserKpiResponse {
    private String employeeId;
    private String period; // DAY, WEEK, MONTH, YEAR
    private KpiMetricItem productivity;   // Năng suất thẩm định trong kỳ
    private KpiMetricItem pendingLoans;   // Hồ sơ vay chờ thẩm định
    private KpiMetricItem pendingKyc;     // Hồ sơ eKYC chờ duyệt
    private KpiMetricItem totalAppraised; // Tổng task đã thẩm định

    private java.util.List<CreditScoreTierDto> creditScoreDistribution; // Biểu đồ phân bổ điểm tín dụng 100% DB
}
