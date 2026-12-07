package com.mypay.employee_service.clients;

import com.mypay.employee_service.dtos.client.CustomerDetailDto;
import com.mypay.employee_service.dtos.client.CustomerProfile360Dto;
import com.mypay.employee_service.dtos.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "customer-service", url = "${mypay.services.customer-uri:http://localhost:8082}")
public interface CustomerServiceClient {

    @GetMapping("/api/v1/internal/customers")
    ApiResponse<List<CustomerDetailDto>> getAllCustomers();

    @GetMapping("/api/v1/internal/customer/account/{accountId}/profile-360")
    ApiResponse<CustomerProfile360Dto> getCustomerProfile360(@PathVariable("accountId") String accountId);
}
