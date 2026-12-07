package com.mypay.statistics_service.clients;

import com.mypay.statistics_service.dtos.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "customer-service", url = "${application.service.customer:http://localhost:8082}")
public interface CustomerServiceClient {

    @GetMapping("/api/v1/internal/kyc/pending-count")
    ApiResponse<Long> getPendingKycCount();
}
