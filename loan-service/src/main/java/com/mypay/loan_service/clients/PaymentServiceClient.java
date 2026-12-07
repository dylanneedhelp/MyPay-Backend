//package com.mypay.loan_service.clients;
//
//import com.mypay.loan_service.dtos.response.ApiResponse;
//import org.springframework.cloud.openfeign.FeignClient;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import java.math.BigDecimal;
//import java.util.Map;
//
//@FeignClient(name = "payment-service", url = "${mypay.services.payment-uri:http://localhost:8085}")
//public interface PaymentServiceClient {
//    @PostMapping("/api/v1/internal/payments/disburse")
//    ApiResponse<String> disburseLoan(@RequestBody Map<String, Object> request);
//    @PostMapping("/api/v1/internal/payments/repay")
//    ApiResponse<String> payLoan(@RequestBody Map<String, Object> request);
//}