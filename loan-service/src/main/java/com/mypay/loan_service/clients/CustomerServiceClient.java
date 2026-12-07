package com.mypay.loan_service.clients;

import com.mypay.loan_service.dtos.response.ApiResponse;
import com.mypay.loan_service.dtos.response.CustomerResponse;
import com.mypay.loan_service.dtos.response.KycProfileResponse;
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
    @GetMapping("/api/v1/internal/customer/account/{accountId}")
    ApiResponse<CustomerResponse> getCustomerByAccountId(@PathVariable("accountId") String accountId);
    @GetMapping("/api/v1/internal/kyc/{accountId}")
    ApiResponse<KycProfileResponse> getKycByAccountId(@PathVariable("accountId") String accountId);
}