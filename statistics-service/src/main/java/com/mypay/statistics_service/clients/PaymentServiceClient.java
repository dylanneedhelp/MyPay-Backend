package com.mypay.statistics_service.clients;

import com.mypay.statistics_service.dtos.response.ApiResponse;
import com.mypay.statistics_service.dtos.response.CashflowSummaryDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "payment-service", url = "${application.service.payment:http://localhost:8085}")
public interface PaymentServiceClient {

    @GetMapping("/api/v1/internal/payments/cashflow-summary")
    ApiResponse<CashflowSummaryDto> getCashflowSummary();

    @GetMapping("/api/v1/internal/payments/cashflow-trend")
    ApiResponse<java.util.List<com.mypay.statistics_service.dtos.response.CashflowTrendDto>> getCashflowTrend(
            @org.springframework.web.bind.annotation.RequestParam("days") int days);
}
