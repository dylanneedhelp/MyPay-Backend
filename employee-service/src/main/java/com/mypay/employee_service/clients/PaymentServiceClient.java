package com.mypay.employee_service.clients;

import com.mypay.employee_service.dtos.client.SalaryDisbursementClientRequest;
import com.mypay.employee_service.dtos.client.SalaryDisbursementClientResponse;
import com.mypay.employee_service.dtos.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service", url = "${mypay.services.payment-uri:http://localhost:8085}")
public interface PaymentServiceClient {

    @PostMapping("/api/v1/internal/payments/salary-disbursement")
    ApiResponse<SalaryDisbursementClientResponse> recordSalaryDisbursement(
            @RequestBody SalaryDisbursementClientRequest request);
}
