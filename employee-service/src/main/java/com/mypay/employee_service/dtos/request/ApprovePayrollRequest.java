package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovePayrollRequest {

    @NotNull(message = "ID bảng lương không được để trống")
    private Long payrollId;

    @NotBlank(message = "Hành động phê duyệt không được để trống (APPROVE / REJECT)")
    private String action; // APPROVE, REJECT

    private String note;
}
