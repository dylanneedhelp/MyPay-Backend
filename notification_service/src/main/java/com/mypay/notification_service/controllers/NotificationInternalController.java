package com.mypay.notification_service.controllers;

import com.mypay.notification_service.dtos.request.NotificationRequest;
import com.mypay.notification_service.dtos.response.ApiResponse;
import com.mypay.notification_service.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/internal/notifications")
@RequiredArgsConstructor
public class NotificationInternalController {

    private final NotificationService notificationService;

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<String>> sendNotification(@RequestBody NotificationRequest request) {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Success")
                .data(notificationService.sendNotification(request))
                .build());
    }
}