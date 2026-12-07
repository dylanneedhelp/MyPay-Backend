package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

// DTO chi tiết một tham số cần cập nhật
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettingItemUpdateDto {

    @NotBlank(message = "Mã cấu hình (settingKey) không được để trống")
    private String settingKey;

    @NotBlank(message = "Giá trị mới (newValue) không được để trống")
    private String newValue;
}
