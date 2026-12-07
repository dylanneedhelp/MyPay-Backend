package com.mypay.employee_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyQrResponse {
    private String qrToken; // Chuỗi token duy nhất của mã QR
    private int expiresInSeconds; // Số giây còn hiệu lực trước khi đổi mã (ví dụ 30s)
    private LocalDate date;
    private LocalDateTime generatedAt;
}
