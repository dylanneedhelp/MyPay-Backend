package com.mypay.payment_service.clients;

import com.mypay.payment_service.dtos.request.BalanceUpdateRequest;
import com.mypay.payment_service.dtos.response.ApiResponse;
import com.mypay.payment_service.dtos.response.WalletResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.Map;

@FeignClient(name = "customer-service", url = "${mypay.services.customer-uri:http://localhost:8082}")
public interface CustomerServiceClient {

    // 1. Lấy thông tin ví dựa vào accountId
    @GetMapping("/api/v1/internal/wallets/account/{accountId}")
    ApiResponse<WalletResponse> getWalletByAccountId(@PathVariable("accountId") String accountId);

    // 2. Gọi API cộng tiền vào ví
    @PostMapping("/api/v1/internal/wallets/{walletId}/add")
    ApiResponse<BigDecimal> addBalance(@PathVariable("walletId") String walletId, @RequestBody BalanceUpdateRequest request);

    @PostMapping("/api/v1/internal/wallets/{walletId}/deduct")
    ApiResponse<BigDecimal> deductBalance(@PathVariable("walletId") String walletId, @RequestBody BalanceUpdateRequest request);

    @GetMapping("/api/v1/internal/wallets/phone/{phoneNumber}")
    ApiResponse<WalletResponse> getWalletByPhoneNumber(@PathVariable("phoneNumber") String phoneNumber);

    @GetMapping("/api/v1/internal/wallets/{walletId}")
    ApiResponse<WalletResponse> getWalletById(@PathVariable("walletId") String walletId);
}