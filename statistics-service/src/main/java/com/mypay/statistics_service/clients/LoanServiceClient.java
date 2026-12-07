package com.mypay.statistics_service.clients;

import com.mypay.statistics_service.dtos.response.ApiResponse;
import com.mypay.statistics_service.dtos.response.EmployeeAuditStatsDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "loan-service", url = "${application.service.loan:http://localhost:8083}")
public interface LoanServiceClient {

    @GetMapping("/api/v1/internal/loans/employee-stats/{employeeId}")
    ApiResponse<EmployeeAuditStatsDto> getEmployeeStats(
            @PathVariable("employeeId") String employeeId,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "period", required = false, defaultValue = "DAY") String period);
}
