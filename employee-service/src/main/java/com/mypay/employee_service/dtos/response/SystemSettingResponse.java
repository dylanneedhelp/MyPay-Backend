package com.mypay.employee_service.dtos.response;

import com.mypay.employee_service.entities.SettingGroup;
import com.mypay.employee_service.entities.SettingValueType;
import lombok.*;

import java.time.LocalDateTime;

// DTO phản hồi thông tin tham số cấu hình hệ thống
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettingResponse {
    private Long id;
    private String settingKey;
    private String settingValue;
    private SettingGroup settingGroup;
    private SettingValueType valueType;
    private String displayName;
    private String description;
    private String updatedBy;
    private LocalDateTime updatedAt;
}
