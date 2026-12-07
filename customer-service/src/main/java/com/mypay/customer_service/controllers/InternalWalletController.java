package com.mypay.customer_service.controllers;

import com.mypay.customer_service.dtos.request.BalanceUpdateRequest;
import com.mypay.customer_service.dtos.response.ApiResponse;
import com.mypay.customer_service.dtos.response.InternalWalletResponse;
import com.mypay.customer_service.dtos.response.KycProfileResponse;
import com.mypay.customer_service.entities.Wallet;
import com.mypay.customer_service.services.KycService;
import com.mypay.customer_service.services.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/internal")
@RequiredArgsConstructor
public class InternalWalletController {

    private final WalletService walletService;
    private final KycService kycService;

    // 1. Lấy thông tin ví và số dư theo customerId
    @GetMapping("/wallets/customer/{customerId}")
    public ResponseEntity<ApiResponse<InternalWalletResponse>> getWalletByCustomer(@PathVariable String customerId) {
        InternalWalletResponse wallet = walletService.getWalletByCustomerId(customerId);
        return ResponseEntity.ok(ApiResponse.<InternalWalletResponse>builder()
                .code(1000)
                .message("Success")
                .data(wallet)
                .build());
    }

    // 2. Lấy thông tin ví theo accountId
    @GetMapping("/wallets/account/{accountId}")
    public ResponseEntity<ApiResponse<InternalWalletResponse>> getWalletByAccount(@PathVariable String accountId) {
        InternalWalletResponse wallet = walletService.getWalletByAccountIdInternal(accountId);
        return ResponseEntity.ok(ApiResponse.<InternalWalletResponse>builder()
                .code(1000)
                .message("Success")
                .data(wallet)
                .build());
    }
    @GetMapping("/wallets/phone/{phoneNumber}")
    public ResponseEntity<ApiResponse<InternalWalletResponse>> getWalletByPhone(@PathVariable String phoneNumber) {
        InternalWalletResponse wallet = walletService.getWalletByPhoneNumber(phoneNumber);
        return ResponseEntity.ok(ApiResponse.<InternalWalletResponse>builder()
                .code(1000)
                .message("Success")
                .data(wallet)
                .build());
    }

    // Lấy thông tin ví theo walletId
    @GetMapping("/wallets/{walletId}")
    public ResponseEntity<ApiResponse<InternalWalletResponse>> getWalletById(@PathVariable String walletId) {
        InternalWalletResponse wallet = walletService.getWalletByIdInternal(walletId);
        return ResponseEntity.ok(ApiResponse.<InternalWalletResponse>builder()
                .code(1000)
                .message("Success")
                .data(wallet)
                .build());
    }
    // 3. Trừ tiền ví (Nhận body chứa amount)
    @PostMapping("/wallets/{walletId}/deduct")
    public ResponseEntity<ApiResponse<BigDecimal>> deductBalance(
            @PathVariable String walletId,
            @RequestBody BalanceUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.<BigDecimal>builder()
                .code(1000)
                .message("Success")
                .data(walletService.deductBalance(walletId, request.getAmount()))
                .build());
    }

    // 4. Cộng tiền ví (Nhận body chứa amount)
    @PostMapping("/wallets/{walletId}/add")
    public ResponseEntity<ApiResponse<BigDecimal>> addBalance(
            @PathVariable String walletId,
            @RequestBody BalanceUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.<BigDecimal>builder()
                .code(1000)
                .message("Success")
                .data(walletService.addBalance(walletId,request.getAmount()))
                .build());
    }

    // 5. Đóng băng số dư ví
    @PostMapping("/wallets/{walletId}/freeze")
    public ResponseEntity<ApiResponse<String>> freezeBalance(
            @PathVariable String walletId,
            @RequestBody BalanceUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(walletService.freezeBalance(walletId, request.getAmount()))
                .build());
    }

    @GetMapping("/kyc/{accountId}")
    public ResponseEntity<ApiResponse<KycProfileResponse>> getKycByAccountId(@PathVariable String accountId) {
        return ResponseEntity.ok(ApiResponse.<KycProfileResponse>builder()
                .code(1000)
                .message("Success")
                .data( kycService.getMyKycStatus(accountId))
                .build());
    }

}