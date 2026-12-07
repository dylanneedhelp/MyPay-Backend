package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalaryContractRequest {

    @NotBlank(message = "Mã nhân viên không được để trống")
    private String employeeId;

    @NotNull(message = "Lương cơ bản không được để trống")
    @DecimalMin(value = "0.0", message = "Lương cơ bản không thể âm")
    private BigDecimal baseSalary;

    private BigDecimal positionAllowance;

    private BigDecimal lunchAllowance;

    private BigDecimal kpiRatePerTask;

    private Integer standardWorkDays;

    private String contractType; // FULL_TIME, PROBATION

    @NotNull(message = "Ngày bắt đầu hiệu lực không được để trống")
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;
}
