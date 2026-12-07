package com.mypay.customer_service.controllers;

import com.mypay.customer_service.dtos.CustomPrincipal;
import com.mypay.customer_service.dtos.request.KycRequest;
import com.mypay.customer_service.dtos.response.ApiResponse;
import com.mypay.customer_service.dtos.response.KycProfileResponse;
import com.mypay.customer_service.entities.KycProfile;
import com.mypay.customer_service.services.KycService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class KycController {

    private final KycService kycService;


    @PostMapping(value = "/customers/kyc", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<String>> submitKyc(Principal principal, @ModelAttribute @Valid KycRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(kycService.submitKyc(principal.getName(), request))
                .build());
    }

    @GetMapping("/customers/kyc")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<KycProfileResponse>> getMyKyc(Principal principal) {
        return ResponseEntity.ok(ApiResponse.<KycProfileResponse>builder()
                .code(1000)
                .message("Success")
                .data(kycService.getMyKycStatus(principal.getName()))
                .build());
    }
    @GetMapping("/appraiser/pending-kycs")
    @PreAuthorize("hasAnyAuthority('APPRAISER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<KycProfileResponse>>> getPendingKycs(
            @RequestParam(defaultValue = "0")int page,
            @RequestParam(defaultValue = "10")int size
    ) {
        return ResponseEntity.ok(ApiResponse.<Page<KycProfileResponse>>builder()
                .code(1000)
                .message("Success")
                .data(kycService.getAllByPending(page,size))
                .build());
    }
    @PutMapping("/admin/kyc/{kycId}/verify")
    @PreAuthorize("hasAnyAuthority('APPRAISER', 'ADMIN')")
    public ResponseEntity<ApiResponse<String>> verifyKyc(
            Principal principal,
            @PathVariable String kycId,
            @RequestParam boolean isApproved,
            @RequestParam(required = false) String rejectionReason) {
        UsernamePasswordAuthenticationToken authToken = (UsernamePasswordAuthenticationToken) principal;
        CustomPrincipal customPrincipal = (CustomPrincipal) authToken.getPrincipal();
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(kycService.verifyKyc(principal.getName(),customPrincipal.getUsername(), kycId, isApproved, rejectionReason))
                .build());
    }
}