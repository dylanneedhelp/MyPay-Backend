package com.mypay.loan_service.controllers;

import com.mypay.loan_service.dtos.response.ApiResponse;
import com.mypay.loan_service.dtos.response.LoanResponse;
import com.mypay.loan_service.services.AdminLoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/internal/loans")
@RequiredArgsConstructor
public class InternalLoanController {

    private final AdminLoanService adminLoanService;

    @GetMapping("/customer/{accountId}")
    public ResponseEntity<ApiResponse<List<LoanResponse>>> getLoansByCustomer(@PathVariable String accountId) {
        return ResponseEntity.ok(ApiResponse.<List<LoanResponse>>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getLoansByCustomer(accountId))
                .build());
    }

    @GetMapping("/employee-stats/{employeeId}")
    public ResponseEntity<ApiResponse<com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse>> getEmployeeStats(
            @PathVariable String employeeId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String role,
            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "DAY") String period) {
        return ResponseEntity.ok(ApiResponse.<com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getEmployeeStats(employeeId, role, period))
                .build());
    }

    @GetMapping("/employee-kpi-monthly")
    public ResponseEntity<ApiResponse<com.mypay.loan_service.dtos.response.EmployeeMonthlyKpiResponse>> getEmployeeMonthlyKpi(
            @org.springframework.web.bind.annotation.RequestParam String employeeId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String role,
            @org.springframework.web.bind.annotation.RequestParam int month,
            @org.springframework.web.bind.annotation.RequestParam int year) {
        return ResponseEntity.ok(ApiResponse.<com.mypay.loan_service.dtos.response.EmployeeMonthlyKpiResponse>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getEmployeeMonthlyKpi(employeeId, role, month, year))
                .build());
    }
}
