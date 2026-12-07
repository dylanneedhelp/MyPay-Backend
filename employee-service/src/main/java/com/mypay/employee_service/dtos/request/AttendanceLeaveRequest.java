package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceLeaveRequest {
    private String employeeId; // Tùy chọn, mặc định lấy từ token nếu nhân viên tự xin

    @NotNull(message = "Ngày bắt đầu nghỉ không được để trống")
    private LocalDate fromDate;

    @NotNull(message = "Ngày kết thúc nghỉ không được để trống")
    private LocalDate toDate;

    @NotBlank(message = "Loại nghỉ phép không được để trống (ANNUAL_LEAVE, SICK_LEAVE, UNPAID_LEAVE)")
    private String leaveType;

    @NotBlank(message = "Lý do nghỉ phép không được để trống")
    private String reason;
}
