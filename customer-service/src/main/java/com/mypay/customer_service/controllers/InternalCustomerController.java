package com.mypay.customer_service.controllers;

import com.mypay.customer_service.dtos.response.ApiResponse;
import com.mypay.customer_service.dtos.response.CustomerResponse;
import com.mypay.customer_service.entities.Customer;
import com.mypay.customer_service.entities.Wallet;
import com.mypay.customer_service.services.CustomerProfileService;
import com.mypay.customer_service.services.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal")
@RequiredArgsConstructor
public class InternalCustomerController {
    private final CustomerProfileService customerProfileService;
    private final com.mypay.customer_service.repositories.KycProfileRepository kycProfileRepository;

    @GetMapping("/kyc/pending-count")
    public ResponseEntity<ApiResponse<Long>> getPendingKycCount() {
        long count = kycProfileRepository.countByStatus("PENDING");
        return ResponseEntity.ok(ApiResponse.<Long>builder()
                .code(1000)
                .message("Success")
                .data(count)
                .build());
    }

    @GetMapping("/customer/account/{accountId}")
    public ResponseEntity<ApiResponse<CustomerResponse>> getWalletByCustomer(@PathVariable String accountId) {
        CustomerResponse customerResponse = customerProfileService.getCustomerByAccountId(accountId);
        return ResponseEntity.ok(ApiResponse.<CustomerResponse>builder()
                .code(1000)
                .message("Success")
                .data(customerResponse)
                .build());
    }

    @GetMapping("/customers")
    public ResponseEntity<ApiResponse<java.util.List<com.mypay.customer_service.dtos.response.CustomerDetailResponse>>> getAllCustomers() {
        return ResponseEntity.ok(ApiResponse.<java.util.List<com.mypay.customer_service.dtos.response.CustomerDetailResponse>>builder()
                .code(1000)
                .message("Success")
                .data(customerProfileService.getAllCustomerDetails())
                .build());
    }

    @GetMapping("/customer/account/{accountId}/profile-360")
    public ResponseEntity<ApiResponse<com.mypay.customer_service.dtos.response.ProfileResponse>> getCustomerProfile360(@PathVariable String accountId) {
        com.mypay.customer_service.dtos.response.ProfileResponse profile = customerProfileService.getProfileByAccountId(accountId);
        return ResponseEntity.ok(ApiResponse.<com.mypay.customer_service.dtos.response.ProfileResponse>builder()
                .code(1000)
                .message("Success")
                .data(profile)
                .build());
    }
}
