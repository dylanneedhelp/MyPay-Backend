package com.mypay.employee_service.dtos.response;

import lombok.*;

import java.time.LocalDateTime;

// DTO phản hồi bản ghi nhật ký kiểm toán quản trị
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAuditLogResponse {
    private Long id;
    private String actorUsername;
    private String actorRole;
    private String action;
    private String targetEntity;
    private String targetKey;
    private String oldValue;
    private String newValue;
    private String ipAddress;
    private String reason;
    private LocalDateTime createdAt;
}
