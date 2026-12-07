package com.mypay.loan_service.controllers;

import com.mypay.loan_service.dtos.CustomPrincipal;
import com.mypay.loan_service.dtos.request.AppraisalRequest;
import com.mypay.loan_service.dtos.request.DecisionRequest;
import com.mypay.loan_service.dtos.response.ApiResponse;
import com.mypay.loan_service.dtos.response.LoanApplicationResponse;
import com.mypay.loan_service.dtos.response.LoanResponse;
import com.mypay.loan_service.dtos.response.ValuationReportResponse;
import com.mypay.loan_service.services.AdminLoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/admin/loans")
@RequiredArgsConstructor
public class AdminLoanController {

    private final AdminLoanService adminLoanService;

    @PostMapping("/applications/{id}/appraise")
    @PreAuthorize("hasAnyAuthority('APPRAISER', 'ADMIN')")
    public ResponseEntity<ApiResponse<String>> appraiseLoan(
            Principal principal,
            @PathVariable String id,
            @RequestBody @Valid AppraisalRequest request) {
        UsernamePasswordAuthenticationToken authToken = (UsernamePasswordAuthenticationToken) principal;
        CustomPrincipal customPrincipal = (CustomPrincipal) authToken.getPrincipal();
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.appraiseLoan(id,principal.getName(),customPrincipal.getUsername() ,request))
                .build());
    }

    @PutMapping("/applications/{id}/decision")
    @PreAuthorize("hasAnyAuthority('APPROVER', 'ADMIN')")
    public ResponseEntity<ApiResponse<String>> decideLoan(
            Principal principal,
            @PathVariable String id,
            @RequestBody @Valid DecisionRequest request) {
        UsernamePasswordAuthenticationToken authToken = (UsernamePasswordAuthenticationToken) principal;
        CustomPrincipal customPrincipal = (CustomPrincipal) authToken.getPrincipal();
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.decideLoan(principal.getName(),customPrincipal.getUsername(),id, request))
                .build());
    }

    @PostMapping("/{loanId}/disburse")
    @PreAuthorize("hasAnyAuthority('ACCOUNTANT', 'ADMIN')")
    public ResponseEntity<ApiResponse<String>> disburseLoan(Principal principal,@PathVariable String loanId) {
        UsernamePasswordAuthenticationToken authToken = (UsernamePasswordAuthenticationToken) principal;
        CustomPrincipal customPrincipal = (CustomPrincipal) authToken.getPrincipal();
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.disburseLoan(principal.getName(),customPrincipal.getUsername(),loanId))
                .build());
    }
    @GetMapping("/applications")
    @PreAuthorize("hasAnyAuthority('APPRAISER','APPROVER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<LoanApplicationResponse>>> getApplications(
            @RequestParam String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ){
        return ResponseEntity.ok(ApiResponse.<Page<LoanApplicationResponse>>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getLoanApplications(status,page,size))
                .build());
    }
    @GetMapping("/loans")
    @PreAuthorize("hasAnyAuthority('ACCOUNTANT', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<LoanResponse>>> getLoans(
            @RequestParam String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.<Page<LoanResponse>>builder()
                .code(1000).message("Success")
                .data(adminLoanService.getLoansByStatus(status, page, size))
                .build());
    }
    @GetMapping("/applications/valuations")
    @PreAuthorize("hasAnyAuthority('APPROVER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<ValuationReportResponse>>> getValuationReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.<Page<ValuationReportResponse>>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getValuationReports(page,size))
                .build());
    }
    @GetMapping("/applications/{applicationId}/valuations")
    @PreAuthorize("hasAnyAuthority('USER','APPROVER','ADMIN')")
    public ResponseEntity<ApiResponse<ValuationReportResponse>> getValuationReport(
            @PathVariable String applicationId) {
        return ResponseEntity.ok(ApiResponse.<ValuationReportResponse>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getValuationReportByapplicationId(applicationId))
                .build());
    }

    @GetMapping("/customer/{accountId}")
    @PreAuthorize("hasAnyAuthority('ADMIN','APPROVER','ACCOUNTANT','APPRAISER')")
    public ResponseEntity<ApiResponse<java.util.List<LoanResponse>>> getLoansByCustomer(@PathVariable String accountId) {
        return ResponseEntity.ok(ApiResponse.<java.util.List<LoanResponse>>builder()
                .code(1000)
                .message("Success")
                .data(adminLoanService.getLoansByCustomer(accountId))
                .build());
    }
}