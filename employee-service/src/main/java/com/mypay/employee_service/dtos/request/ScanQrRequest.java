package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScanQrRequest {
    @NotBlank(message = "Mã QR token không được để trống")
    private String qrToken;

    private String note;
}
