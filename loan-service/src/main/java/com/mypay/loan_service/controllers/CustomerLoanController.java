package com.mypay.loan_service.controllers;

import com.mypay.loan_service.dtos.request.DecisionRequest;
import com.mypay.loan_service.dtos.request.LoanSimulationRequest;
import com.mypay.loan_service.dtos.response.*;
import com.mypay.loan_service.entities.InterestRateConfig;
import com.mypay.loan_service.entities.RepaymentSchedule;
import com.mypay.loan_service.services.CustomerLoanService;
import com.mypay.loan_service.services.InterestRateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('USER')")
public class CustomerLoanController {
    private final CustomerLoanService customerLoanService;
    private final InterestRateService interestRateService;

    @GetMapping("/interest-rates")
    public ResponseEntity<ApiResponse<List<InterestRateConfig>>> getActiveRates() {
        return ResponseEntity.ok(ApiResponse.<List<InterestRateConfig>>builder()
                .code(1000)
                .message("Success")
                .data(interestRateService.getActiveRates())
                .build());
    }

    @PostMapping("/simulate-schedule")
    public ResponseEntity<ApiResponse<LoanSimulationResponse>> simulateSchedule(@RequestBody @Valid LoanSimulationRequest request) {
        return ResponseEntity.ok(ApiResponse.<LoanSimulationResponse>builder()
                .code(1000)
                .message("Mô phỏng lịch trả nợ thành công")
                .data(customerLoanService.simulateLoanSchedule(request))
                .build());
    }

    @PostMapping("/{loanId}/accept")
    public ResponseEntity<ApiResponse<String>> acceptLoan(Principal principal, @PathVariable String loanId, @RequestBody DecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(customerLoanService.acceptLoan(loanId, principal.getName(), request))
                .build());
    }

    @PostMapping("/{applicationId}/reject")
    public ResponseEntity<ApiResponse<String>> rejectLoan(Principal principal, @PathVariable String applicationId) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(customerLoanService.rejectLoan(applicationId, principal.getName()))
                .build());
    }
    @PostMapping("/schedules/{scheduleId}/repay")
    public ResponseEntity<ApiResponse<RepaymentResponse>> repayInstallment(Principal principal, @PathVariable String scheduleId) {
        return ResponseEntity.ok(ApiResponse.<RepaymentResponse>builder()
                .code(1000)
                .message("Success")
                .data(customerLoanService.repayInstallment(principal.getName(), scheduleId))
                .build());
    }
    @GetMapping("/customer/{loanId}/schedules")
    public ResponseEntity<ApiResponse<Page<RepaymentScheduleResponse>>> getLoanSchedules(
            @PathVariable String loanId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(ApiResponse.<Page<RepaymentScheduleResponse>>builder()
                .code(1000)
                .message("Success")
                .data(customerLoanService.getSchedulesByLoan(loanId, page, size))
                .build());
    }
    @GetMapping("/customer/applications")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<List<LoanApplicationResponse>>> getMyApplications(Principal principal) {
        return ResponseEntity.ok(ApiResponse.<List<LoanApplicationResponse>>builder()
                .code(1000).message("Success").data(customerLoanService.getMyApplications(principal.getName())).build());
    }
    @GetMapping("/customer/my-loans")
    public ResponseEntity<ApiResponse<Page<LoanResponse>>> getMyLoans(Principal principal,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.<Page<LoanResponse>>builder()
                .code(1000)
                .message("Success")
                .data(customerLoanService.getMyLoans(principal.getName(),page,size))
                .build());
    }
    @GetMapping("/schedules/{scheduleId}/status")
    public ResponseEntity<ApiResponse<String>> checkScheduleStatus(@PathVariable String scheduleId) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(customerLoanService.checkScheduleStatus(scheduleId))
                .build());
    }
}
