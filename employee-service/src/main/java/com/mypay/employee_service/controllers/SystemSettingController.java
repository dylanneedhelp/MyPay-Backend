package com.mypay.employee_service.controllers;

import com.mypay.employee_service.dtos.request.BatchSettingUpdateRequest;
import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.dtos.response.SystemSettingResponse;
import com.mypay.employee_service.services.SystemSettingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employees/settings")
@RequiredArgsConstructor
public class SystemSettingController {

    private final SystemSettingService settingService;

    /**
     * Lấy toàn bộ danh sách tham số cấu hình toàn hệ sinh thái
     */
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT', 'APPROVER', 'APPRAISER')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> getAllSettings() {
        List<SystemSettingResponse> settings = settingService.getAllSettings();
        return ResponseEntity.ok(ApiResponse.<List<SystemSettingResponse>>builder()
                .code(200)
                .message("Lấy danh sách cấu hình hệ thống thành công")
                .data(settings)
                .build());
    }

    /**
     * Cập nhật hàng loạt tham số cấu hình (Chỉ dành riêng cho quyền ADMIN)
     */
    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> updateSettings(
            @RequestBody @Valid BatchSettingUpdateRequest request,
            Authentication authentication,
            HttpServletRequest servletRequest) {

        String adminUsername = authentication != null ? authentication.getName() : "admin";
        String clientIp = extractClientIp(servletRequest);

        List<SystemSettingResponse> updated = settingService.updateSettings(request, adminUsername, clientIp);

        return ResponseEntity.ok(ApiResponse.<List<SystemSettingResponse>>builder()
                .code(200)
                .message("Cập nhật tham số cấu hình và ghi nhận nhật ký kiểm toán thành công!")
                .data(updated)
                .build());
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
