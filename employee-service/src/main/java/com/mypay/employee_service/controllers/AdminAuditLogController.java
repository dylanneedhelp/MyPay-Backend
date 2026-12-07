package com.mypay.employee_service.controllers;

import com.mypay.employee_service.dtos.request.AuditLogFilterRequest;
import com.mypay.employee_service.dtos.response.AdminAuditLogResponse;
import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.services.AdminAuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/employees/audit-logs")
@RequiredArgsConstructor
public class AdminAuditLogController {

    private final AdminAuditLogService auditLogService;

    /**
     * Tra cứu danh sách nhật ký kiểm toán quản trị (Audit Trail)
     */
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminAuditLogResponse>>> getAuditLogs(
            @ModelAttribute AuditLogFilterRequest filterRequest) {

        Page<AdminAuditLogResponse> logs = auditLogService.getAuditLogs(filterRequest);

        return ResponseEntity.ok(ApiResponse.<Page<AdminAuditLogResponse>>builder()
                .code(200)
                .message("Lấy danh sách nhật ký kiểm toán thành công")
                .data(logs)
                .build());
    }
}
