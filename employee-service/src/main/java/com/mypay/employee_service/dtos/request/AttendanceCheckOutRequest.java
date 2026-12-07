package com.mypay.employee_service.dtos.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceCheckOutRequest {
    private String employeeId; // Nếu để trống, tự động lấy từ Token hiện tại
    private String note;
}
