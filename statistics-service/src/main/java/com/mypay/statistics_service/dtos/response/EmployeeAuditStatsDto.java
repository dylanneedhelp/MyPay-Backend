package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeAuditStatsDto {
    private String employeeId;
    private String period;
    private long currentPeriodTasks;
    private long previousPeriodTasks;
    private long totalTasks;
    private long approvedCount;
    private long rejectedCount;
    private long pendingApplicationsCount;
    private long pendingApprovalsCount;
    private long pendingDisbursementsCount;

    private java.util.List<CreditScoreTierDto> creditScoreDistribution;
    private java.util.List<DecisionStatDto> decisionStats;
    private java.util.List<LoanTierDto> loanAmountTiers;
}
