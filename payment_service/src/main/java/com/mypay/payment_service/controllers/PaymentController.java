package com.mypay.payment_service.controllers;

import com.mypay.payment_service.dtos.request.TopUpRequest;
import com.mypay.payment_service.dtos.request.TranferRequest;
import com.mypay.payment_service.dtos.request.WithdrawRequest;
import com.mypay.payment_service.dtos.response.ApiResponse;
import com.mypay.payment_service.dtos.response.TransactionResponse;
import com.mypay.payment_service.dtos.response.TransactionDetailResponse;
import com.mypay.payment_service.services.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final TransactionService transactionService;

    @PostMapping("/top-up")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<TransactionDetailResponse>> topUpWallet(
            Principal principal,
            @RequestBody @Valid TopUpRequest request) {

        return ResponseEntity.ok(ApiResponse.<TransactionDetailResponse>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.topUpWallet(principal.getName(), request.getAmount(),request.getNote()))
                .build());
    }
    @PostMapping("/transfer")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<TransactionDetailResponse>> transfer(
            Principal principal,
            @RequestBody @Valid TranferRequest request) {

        return ResponseEntity.ok(ApiResponse.<TransactionDetailResponse>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.transferMoney(principal.getName(), request.getRecipientPhone() ,request.getAmount(),request.getNote()))
                .build());
    }
    @PostMapping("/withdraw")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<TransactionDetailResponse>> withdrawWallet(
            Principal principal,
            @RequestBody @Valid WithdrawRequest request) {

        return ResponseEntity.ok(ApiResponse.<TransactionDetailResponse>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.withdrawWallet(principal.getName(), request.getAmount()))
                .build());
    }
    @GetMapping("/history")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<Page<TransactionResponse>>> getTransactionHistory(
            Principal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.<Page<TransactionResponse>>builder()
                .code(1000)
                .message("Success")
                .data(transactionService.getTransactionHistory(principal.getName(),page,size))
                .build());
    }
}
