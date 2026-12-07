package com.mypay.employee_service.dtos.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceResponse {
    private String employeeId;
    private String employeeName;
    private String department;
    private String role;
    private int month;
    private int year;

    // KPI Metrics
    private int kpiTarget;
    private int kpiCompleted;
    private double kpiCompletionRate;
    private BigDecimal kpiBonusRate;
    private BigDecimal estimatedKpiBonus;

    // Attendance Metrics
    private int totalWorkDays;
    private int standardWorkDays; // 22
    private double totalWorkHours;
    private int totalLateDays;
    private int totalLeaveDays;
    private double attendanceComplianceRate;

    // Weekly performance distribution for chart visualization
    private List<WeeklyPerformanceDto> weeklyStats;

    // Latest payroll preview
    private BigDecimal estimatedNetSalary;
    private String payrollStatus; // DRAFT, PENDING_APPROVAL, APPROVED, PAID, NOT_YET_CALCULATED

    // Sparkline trend lists (Dữ liệu thực tế từ CSDL)
    private List<Double> salaryHistoryTrend;
    private List<Double> kpiHistoryTrend;
    private List<Double> weeklyTaskTrend;
    private List<Double> weeklyHoursTrend;

    // Alias getters for frontend compatibility
    public int getCompletedTasks() {
        return this.kpiCompleted;
    }

    public BigDecimal getKpiRatePerTask() {
        return this.kpiBonusRate;
    }

    public int getActualWorkDays() {
        return this.totalWorkDays;
    }

    public int getLateDays() {
        return this.totalLateDays;
    }

    public int getLeaveDays() {
        return this.totalLeaveDays;
    }

    public double getComplianceRate() {
        return this.attendanceComplianceRate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WeeklyPerformanceDto {
        private String weekLabel; // "Tuần 1", "Tuần 2", "Tuần 3", "Tuần 4"
        private int tasksCount;
        private double workHours;
    }
}
