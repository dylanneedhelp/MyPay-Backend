package com.mypay.loan_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeAuditStatsResponse {
    private String employeeId;
    private String period; // DAY, WEEK, MONTH, YEAR

    // Current period metrics
    private long currentPeriodTasks;
    // Previous period metrics (for growth comparison)
    private long previousPeriodTasks;
    // Total all time
    private long totalTasks;

    // Approver specific
    private long approvedCount;
    private long rejectedCount;

    // Pending queue counts
    private long pendingApplicationsCount; // PENDING
    private long pendingApprovalsCount;     // APPRAISING
    private long pendingDisbursementsCount; // SIGNED

    // Chart data 100% computed from Database
    private java.util.List<CreditScoreTierDto> creditScoreDistribution;
    private java.util.List<DecisionStatDto> decisionStats;
    private java.util.List<LoanTierDto> loanAmountTiers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreditScoreTierDto {
        private String tier;
        private long count;
        private String color;
        private String desc;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DecisionStatDto {
        private String name;
        private long value;
        private String color;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoanTierDto {
        private String tier;
        private long count;
        private String color;
    }
}
