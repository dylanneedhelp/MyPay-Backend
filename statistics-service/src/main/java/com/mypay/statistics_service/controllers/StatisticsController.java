package com.mypay.statistics_service.controllers;

import com.mypay.statistics_service.dtos.response.*;
import com.mypay.statistics_service.entities.LoanStats;
import com.mypay.statistics_service.entities.PerformanceStats;
import com.mypay.statistics_service.entities.UserStats;
import com.mypay.statistics_service.repositories.LoanStatsRepository;
import com.mypay.statistics_service.repositories.PerformanceStatsRepository;
import com.mypay.statistics_service.repositories.UserStatsRepository;
import com.mypay.statistics_service.services.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@RestController
@RequestMapping("/api/v1/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final UserStatsRepository userStatsRepository;
    private final LoanStatsRepository loanStatsRepository;
    private final PerformanceStatsRepository performanceStatsRepository;
    private final DashboardService dashboardService;

    // --- DASHBOARD APIs ---
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/dashboard/overview")
    public ResponseEntity<ApiResponse<DashboardOverviewResponse>> getDashboardOverview(
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(ApiResponse.<DashboardOverviewResponse>builder()
                .code(200)
                .message("Fetched dashboard overview successfully")
                .data(dashboardService.getDashboardOverview(days))
                .build());
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/dashboard/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getDashboardSummary() {
        return ResponseEntity.ok(ApiResponse.<DashboardSummaryResponse>builder()
                .code(200)
                .message("Fetched dashboard summary successfully")
                .data(dashboardService.getDashboardSummary())
                .build());
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/dashboard/users")
    public ResponseEntity<ApiResponse<List<ChartDataResponse>>> getDashboardNewUsers() {
        return ResponseEntity.ok(ApiResponse.<List<ChartDataResponse>>builder()
                .code(200)
                .message("Fetched dashboard user stats successfully")
                .data(dashboardService.getNewUsersLast7Days())
                .build());
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/dashboard/loans/status")
    public ResponseEntity<ApiResponse<List<ChartDataResponse>>> getDashboardLoanStatus() {
        return ResponseEntity.ok(ApiResponse.<List<ChartDataResponse>>builder()
                .code(200)
                .message("Fetched dashboard loan status successfully")
                .data(dashboardService.getLoanStatusDistribution())
                .build());
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/dashboard/loans/npl-distribution")
    public ResponseEntity<ApiResponse<NplDistributionResponse>> getDashboardNplDistribution() {
        return ResponseEntity.ok(ApiResponse.<NplDistributionResponse>builder()
                .code(200)
                .message("Fetched NPL and 5 debt groups distribution successfully")
                .data(dashboardService.getNplDistribution())
                .build());
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/dashboard/revenue/trend")
    public ResponseEntity<ApiResponse<List<RevenueTrendResponse>>> getDashboardRevenueTrend(
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(ApiResponse.<List<RevenueTrendResponse>>builder()
                .code(200)
                .message("Fetched revenue trend successfully")
                .data(dashboardService.getRevenueTrend(days))
                .build());
    }
    // -----------------------

    // Lấy thống kê tổng quan hệ thống (ví dụ User)
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserStatsResponse>>> getAllUserStats() {
        List<UserStatsResponse> stats = StreamSupport.stream(userStatsRepository.findAll().spliterator(), false)
                .map(entity -> UserStatsResponse.builder()
                        .username(entity.getUsername())
                        .registrationDate(entity.getRegistrationDate())
                        .role(entity.getRole())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<UserStatsResponse>>builder()
                .code(200)
                .message("Fetched user statistics successfully")
                .data(stats)
                .build());
    }

    // Lấy thống kê khoản vay
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPROVER')")
    @GetMapping("/loans")
    public ResponseEntity<ApiResponse<List<LoanStatsResponse>>> getAllLoanStats() {
        List<LoanStatsResponse> stats = StreamSupport.stream(loanStatsRepository.findAll().spliterator(), false)
                .map(entity -> LoanStatsResponse.builder()
                        .loanId(entity.getLoanId())
                        .status(entity.getStatus())
                        .amount(entity.getAmount())
                        .customerId(entity.getCustomerId())
                        .actorId(entity.getActorId())
                        .lastModifiedDate(entity.getLastModifiedDate())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<LoanStatsResponse>>builder()
                .code(200)
                .message("Fetched loan statistics successfully")
                .data(stats)
                .build());
    }

    // Xem năng suất cá nhân (Personal Dashboard) của nhân viên
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @GetMapping("/performance/{employeeId}")
    public ResponseEntity<ApiResponse<List<PerformanceStatsResponse>>> getPerformanceStatsByEmployee(@PathVariable String employeeId) {
        List<PerformanceStatsResponse> stats = performanceStatsRepository.findByEmployeeId(employeeId).stream()
                .map(entity -> PerformanceStatsResponse.builder()
                        .employeeId(entity.getEmployeeId())
                        .role(entity.getRole())
                        .actionType(entity.getActionType())
                        .referenceId(entity.getReferenceId())
                        .actionDate(entity.getActionDate())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<PerformanceStatsResponse>>builder()
                .code(200)
                .message("Fetched performance statistics successfully")
                .data(stats)
                .build());
    }

    // Tổng hợp KPI năng suất cá nhân (Hôm nay vs Hôm qua, Growth %, Recent Tasks)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @GetMapping("/performance/summary/{employeeId}")
    public ResponseEntity<ApiResponse<PersonalProductivityResponse>> getPersonalProductivitySummary(@PathVariable String employeeId) {
        return ResponseEntity.ok(ApiResponse.<PersonalProductivityResponse>builder()
                .code(200)
                .message("Fetched personal productivity summary successfully")
                .data(dashboardService.getPersonalProductivity(employeeId))
                .build());
    }

    // 1 API KPI duy nhất cho Appraiser Dashboard (Giá trị + Note + Xu hướng)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER')")
    @GetMapping("/dashboard/kpi/appraiser")
    public ResponseEntity<ApiResponse<AppraiserKpiResponse>> getAppraiserKpis(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false, defaultValue = "DAY") String period) {
        return ResponseEntity.ok(ApiResponse.<AppraiserKpiResponse>builder()
                .code(200)
                .message("Fetched Appraiser KPIs successfully")
                .data(dashboardService.getAppraiserKpis(employeeId, period))
                .build());
    }

    // 1 API KPI duy nhất cho Approver Dashboard (Giá trị + Note + Xu hướng)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPROVER')")
    @GetMapping("/dashboard/kpi/approver")
    public ResponseEntity<ApiResponse<ApproverKpiResponse>> getApproverKpis(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false, defaultValue = "DAY") String period) {
        return ResponseEntity.ok(ApiResponse.<ApproverKpiResponse>builder()
                .code(200)
                .message("Fetched Approver KPIs successfully")
                .data(dashboardService.getApproverKpis(employeeId, period))
                .build());
    }

    // 1 API KPI duy nhất cho Accountant Dashboard (Giá trị + Note + Xu hướng)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    @GetMapping("/dashboard/kpi/accountant")
    public ResponseEntity<ApiResponse<AccountantKpiResponse>> getAccountantKpis(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false, defaultValue = "DAY") String period) {
        return ResponseEntity.ok(ApiResponse.<AccountantKpiResponse>builder()
                .code(200)
                .message("Fetched Accountant KPIs successfully")
                .data(dashboardService.getAccountantKpis(employeeId, period))
                .build());
    }
}
