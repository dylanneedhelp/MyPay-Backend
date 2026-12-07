package com.mypay.notification_service.controllers;

import com.mypay.notification_service.dtos.request.DeviceTokenRequest;
import com.mypay.notification_service.dtos.response.ApiResponse;
import com.mypay.notification_service.dtos.response.NotificationResponse;
import com.mypay.notification_service.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getMyNotifications(
            Principal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.<Page<NotificationResponse>>builder()
                .code(1000)
                .message("Success")
                .data(notificationService.getMyNotifications(principal.getName(),page,size))
                .build());
    }

    @PutMapping("/{id}/read")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<String>> markAsRead(Principal principal, @PathVariable String id) {
        notificationService.markAsRead(id, principal.getName());
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data("Đã đánh dấu đọc thông báo")
                .build());
    }
    @PostMapping("/device-token")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<ApiResponse<String>> saveDeviceToken(Principal principal, @RequestBody DeviceTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(notificationService.saveDeviceToken(principal.getName(), request.getToken()))
                .build());
    }
}