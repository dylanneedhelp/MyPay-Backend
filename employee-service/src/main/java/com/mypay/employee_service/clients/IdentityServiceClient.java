package com.mypay.employee_service.clients;

import com.mypay.employee_service.dtos.client.UserAccountDto;
import com.mypay.employee_service.dtos.request.EmployeeRegisterRequest;
import com.mypay.employee_service.dtos.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "identity-service", url = "${mypay.services.identity-uri:http://localhost:8081}")
public interface IdentityServiceClient {

    @PostMapping("/api/v1/auth/register-employee")
    ApiResponse<String> registerAccount(
            @RequestHeader("Authorization") String token,
            @RequestBody EmployeeRegisterRequest request);

    @GetMapping("/api/v1/internal/users")
    ApiResponse<List<UserAccountDto>> getAllAccounts();

    @GetMapping("/api/v1/internal/users/{userId}")
    ApiResponse<UserAccountDto> getAccountById(@PathVariable("userId") String userId);

    @PutMapping("/api/v1/internal/users/{userId}/toggle-lock")
    ApiResponse<Boolean> toggleLockUser(
            @PathVariable("userId") String userId,
            @RequestParam(value = "targetLocked", required = false) Boolean targetLocked);
}
