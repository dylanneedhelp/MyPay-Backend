package com.mypay.employee_service.dtos.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

// DTO yêu cầu cập nhật hàng loạt tham số cấu hình kèm lý do kiểm toán
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchSettingUpdateRequest {

    @NotEmpty(message = "Danh sách tham số cập nhật không được rỗng")
    @Valid
    private List<SystemSettingItemUpdateDto> settings;

    @NotBlank(message = "Lý do điều chỉnh cấu hình không được để trống (bắt buộc cho Audit Trail)")
    private String reason;
}
