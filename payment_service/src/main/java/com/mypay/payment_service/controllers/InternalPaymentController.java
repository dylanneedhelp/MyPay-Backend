package com.mypay.payment_service.controllers;

import com.mypay.payment_service.dtos.response.ApiResponse;
import com.mypay.payment_service.dtos.response.CashflowSummaryResponse;
import com.mypay.payment_service.dtos.response.CashflowTrendResponse;
import com.mypay.payment_service.services.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/internal/payments")
@RequiredArgsConstructor
public class InternalPaymentController {

    private final TransactionService transactionService;

    // Lấy tổng quan số dư quỹ và trạng thái dòng tiền
    @GetMapping("/cashflow-summary")
    public ResponseEntity<ApiResponse<CashflowSummaryResponse>> getCashflowSummary() {
        return ResponseEntity.ok(ApiResponse.<CashflowSummaryResponse>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.getCashflowSummary())
                .build());
    }

    // Lấy xu hướng giải ngân & thu nợ N ngày qua (100% DB)
    @GetMapping("/cashflow-trend")
    public ResponseEntity<ApiResponse<List<CashflowTrendResponse>>> getCashflowTrend(
            @RequestParam(name = "days", defaultValue = "7") int days) {
        return ResponseEntity.ok(ApiResponse.<List<CashflowTrendResponse>>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.getCashflowTrend(days))
                .build());
    }

    // Ghi nhận giải ngân chi trả lương từ employee-service
    @org.springframework.web.bind.annotation.PostMapping("/salary-disbursement")
    public ResponseEntity<ApiResponse<com.mypay.payment_service.dtos.response.SalaryDisbursementResponse>> disburseSalary(
            @org.springframework.web.bind.annotation.RequestBody com.mypay.payment_service.dtos.request.SalaryDisbursementRequest request) {
        return ResponseEntity.ok(ApiResponse.<com.mypay.payment_service.dtos.response.SalaryDisbursementResponse>builder()
                .code(1000)
                .message("Chi trả lương thành công và đã ghi vào Sổ cái")
                .data(transactionService.processSalaryDisbursement(request))
                .build());
    }
}
