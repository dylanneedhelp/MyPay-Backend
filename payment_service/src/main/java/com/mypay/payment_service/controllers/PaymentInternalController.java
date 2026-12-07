//package com.mypay.payment_service.controllers;
//
//import com.mypay.payment_service.dtos.response.ApiResponse;
//import com.mypay.payment_service.services.TransactionService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//import java.math.BigDecimal;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/api/v1/internal/payments")
//@RequiredArgsConstructor
//public class PaymentInternalController {
//    private final TransactionService transactionService;
//
//    @PostMapping("/disburse")
//    public ResponseEntity<ApiResponse<String>> disburseLoan(@RequestBody Map<String, Object> request) {
//        String loanId = (String) request.get("loanId");
//        String accountId = (String) request.get("accountId");
//        BigDecimal amount = new BigDecimal(request.get("amount").toString());
//        return ResponseEntity.ok(ApiResponse.<String>builder()
//                .code(1000)
//                .message("Success")
//                .data(transactionService.processSagaDisbursement(loanId, accountId, amount);)
//                .build());
//    }
//    @PostMapping("/repay")
//    public ResponseEntity<ApiResponse<String>> repayLoan(@RequestBody Map<String, Object> request) {
//        String loanId = (String) request.get("loanId");
//        String accountId = (String) request.get("accountId");
//        BigDecimal amount = new BigDecimal(request.get("amount").toString());
//
//        return ResponseEntity.ok(ApiResponse.<String>builder()
//                .code(1000)
//                .message("Success")
//                .data(transactionService.processLoanRepayment(loanId, accountId, amount))
//                .build());
//    }
//}
