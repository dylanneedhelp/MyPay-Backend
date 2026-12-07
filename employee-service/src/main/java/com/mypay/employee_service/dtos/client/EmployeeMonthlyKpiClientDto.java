package com.mypay.employee_service.dtos.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeMonthlyKpiClientDto {
    private String employeeId;
    private String role;
    private Integer month;
    private Integer year;
    private long completedTasksCount;
}
