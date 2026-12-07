package com.mypay.loan_service.controllers;

import com.mypay.loan_service.dtos.request.LoanApplyRequest;
import com.mypay.loan_service.dtos.response.ApiResponse;
import com.mypay.loan_service.dtos.response.LoanApplicationResponse;
import com.mypay.loan_service.entities.LoanApplication;
import com.mypay.loan_service.services.LoanApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('USER')")
public class LoanController {

    private final LoanApplicationService loanApplicationService;

    @PostMapping(value = "/apply",consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<String>> applyForLoan(Principal principal,
                                                            @ModelAttribute LoanApplyRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(loanApplicationService.applyForLoan(principal.getName(), request))
                .build());
    }

    @GetMapping("/my-applications")
    public ResponseEntity<ApiResponse<List<LoanApplicationResponse>>> getMyApplications(Principal principal) {
        return ResponseEntity.ok(ApiResponse.<List<LoanApplicationResponse>>builder()
                .code(1000)
                .message("Success")
                .data(loanApplicationService.getMyApplications(principal.getName()))
                .build());
    }
}