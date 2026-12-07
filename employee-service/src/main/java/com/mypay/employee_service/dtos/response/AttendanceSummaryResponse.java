package com.mypay.employee_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryResponse {
    private String employeeId;
    private String employeeName;
    private String avatar;
    private String department;
    private String role;
    private Integer month;
    private Integer year;
    private long totalWorkDays;
    private Double totalWorkHours;
    private long totalLateDays;
    private long totalLeaveDays;
    private Double complianceRate; // Tỷ lệ đúng giờ (0 - 100%)
}
