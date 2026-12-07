package com.mypay.loan_service.controllers;

import com.mypay.loan_service.dtos.request.InterestRateConfigRequest;
import com.mypay.loan_service.dtos.response.ApiResponse;
import com.mypay.loan_service.entities.InterestRateConfig;
import com.mypay.loan_service.services.InterestRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/interest-rates")
@RequiredArgsConstructor
public class InterestRateController {

    private final InterestRateService interestRateService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<InterestRateConfig>>> getActiveRates() {
        return ResponseEntity.ok(ApiResponse.<List<InterestRateConfig>>builder()
                .code(1000)
                .message("Success")
                .data(interestRateService.getActiveRates())
                .build());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ApiResponse<String>> createRateConfig(@RequestBody InterestRateConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Tạo gói lãi suất thành công")
                .data(interestRateService.createRateConfig(request))
                .build());
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ApiResponse<String>> updateRateConfig(
            @PathVariable String id,
            @RequestBody InterestRateConfigRequest config) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Cập nhật gói lãi suất thành công")
                .data(interestRateService.updateRateConfig(id, config))
                .build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ApiResponse<String>> deleteRateConfig(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(interestRateService.deleteRateConfig(id))
                .build());
    }
}