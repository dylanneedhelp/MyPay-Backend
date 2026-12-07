package com.mypay.employee_service.controllers;

import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.dtos.response.Customer360Response;
import com.mypay.employee_service.dtos.response.CustomerSummaryResponse;
import com.mypay.employee_service.services.CustomerAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employees/customers")
@RequiredArgsConstructor
public class CustomerAdminController {

    private final CustomerAdminService customerAdminService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerSummaryResponse>>> getCustomers(
            @ModelAttribute com.mypay.employee_service.dtos.request.CustomerFilterRequest filterRequest) {

        List<CustomerSummaryResponse> customers = customerAdminService.getAllCustomers(filterRequest);
        return ResponseEntity.ok(ApiResponse.<List<CustomerSummaryResponse>>builder()
                .code(200)
                .message("Fetched customers successfully")
                .data(customers)
                .build());
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @GetMapping("/{accountId}/360")
    public ResponseEntity<ApiResponse<Customer360Response>> getCustomer360(@PathVariable String accountId) {
        Customer360Response customer360 = customerAdminService.getCustomer360(accountId);
        return ResponseEntity.ok(ApiResponse.<Customer360Response>builder()
                .code(200)
                .message("Fetched Customer 360 successfully")
                .data(customer360)
                .build());
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping("/{accountId}/toggle-lock")
    public ResponseEntity<ApiResponse<Boolean>> toggleLockCustomer(
            @PathVariable String accountId,
            @RequestBody(required = false) java.util.Map<String, Object> body) {
        Boolean targetLocked = null;
        if (body != null && body.containsKey("targetLocked")) {
            Object val = body.get("targetLocked");
            if (val instanceof Boolean) {
                targetLocked = (Boolean) val;
            }
        }
        boolean isLocked = customerAdminService.toggleLockCustomer(accountId, targetLocked);
        return ResponseEntity.ok(ApiResponse.<Boolean>builder()
                .code(200)
                .message(isLocked ? "Tài khoản khách hàng đã bị khóa" : "Tài khoản khách hàng đã được mở khóa")
                .data(isLocked)
                .build());
    }
}
