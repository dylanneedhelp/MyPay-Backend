package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApproverKpiResponse {
    private String employeeId;
    private String period; // DAY, WEEK, MONTH, YEAR
    private KpiMetricItem todayDecisions;   // Quyết định phê duyệt trong kỳ
    private KpiMetricItem pendingApproval;  // Hồ sơ chờ phê duyệt (APPRAISING)
    private KpiMetricItem approvalRate;     // Tỷ lệ phê duyệt %
    private KpiMetricItem totalApproved;    // Tổng số hồ sơ đã phê duyệt

    private java.util.List<DecisionStatDto> decisionStats; // Biểu đồ tròn tỷ lệ quyết định 100% DB
    private java.util.List<LoanTierDto> loanAmountTiers;    // Biểu đồ cột phân bổ hạn mức duyệt 100% DB
}
