package com.mypay.employee_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendancePunchDto {
    private Long id;
    private String punchType; // IN, OUT
    private LocalDateTime punchTime;
    private String punchMethod; // QR_ROTATING, MANUAL_BUTTON, KIOSK
    private String note;
}
