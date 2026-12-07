package com.mypay.loan_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeMonthlyKpiResponse {
    private String employeeId;
    private String role;
    private Integer month;
    private Integer year;
    private long completedTasksCount;
}
