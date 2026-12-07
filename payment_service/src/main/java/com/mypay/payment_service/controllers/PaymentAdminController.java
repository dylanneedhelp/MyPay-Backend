package com.mypay.payment_service.controllers;

import com.mypay.payment_service.dtos.request.TransactionFilterRequest;
import com.mypay.payment_service.dtos.response.ApiResponse;
import com.mypay.payment_service.dtos.response.CashflowSummaryResponse;
import com.mypay.payment_service.dtos.response.TransactionAdminResponse;
import com.mypay.payment_service.services.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/admin")
@RequiredArgsConstructor
public class PaymentAdminController {

    private final TransactionService transactionService;

    // Kế toán & Admin xem Sổ cái (Ledger) với bộ lọc mạnh mẽ
    @GetMapping("/transactions")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    public ResponseEntity<ApiResponse<Page<TransactionAdminResponse>>> getTransactions(
            @ModelAttribute TransactionFilterRequest request) {
        return ResponseEntity.ok(ApiResponse.<Page<TransactionAdminResponse>>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.filterTransactions(request))
                .build());
    }

    // Xem chi tiết 1 giao dịch (Biên lai điện tử)
    @GetMapping("/transactions/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    public ResponseEntity<ApiResponse<TransactionAdminResponse>> getTransactionDetail(
            @PathVariable("id") String id) {
        return ResponseEntity.ok(ApiResponse.<TransactionAdminResponse>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.getTransactionAdminDetail(id))
                .build());
    }

    // Thống kê nhanh tổng quan dòng tiền (Cashflow Summary)
    @GetMapping("/transactions/cashflow-summary")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    public ResponseEntity<ApiResponse<CashflowSummaryResponse>> getCashflowSummary() {
        return ResponseEntity.ok(ApiResponse.<CashflowSummaryResponse>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.getCashflowSummary())
                .build());
    }

    // Xuất Sổ cái giao dịch ra file Excel (.xlsx) chuẩn kế toán
    @GetMapping("/transactions/export-excel")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    public ResponseEntity<byte[]> exportTransactionsExcel(
            @ModelAttribute TransactionFilterRequest request) throws java.io.IOException {
        byte[] excelData = transactionService.exportTransactionsToExcel(request);
        String filename = "So_Cai_Giao_Dich_" + java.time.LocalDate.now() + ".xlsx";

        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .body(excelData);
    }
}