package com.mypay.employee_service.clients;

import com.mypay.employee_service.dtos.client.EmployeeMonthlyKpiClientDto;
import com.mypay.employee_service.dtos.client.LoanDetailDto;
import com.mypay.employee_service.dtos.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "loan-service", url = "${mypay.services.loan-uri:http://localhost:8083}")
public interface LoanServiceClient {

    @GetMapping("/api/v1/internal/loans/customer/{accountId}")
    ApiResponse<List<LoanDetailDto>> getLoansByCustomer(@PathVariable("accountId") String accountId);

    @GetMapping("/api/v1/internal/loans/employee-kpi-monthly")
    ApiResponse<EmployeeMonthlyKpiClientDto> getEmployeeMonthlyKpi(
            @RequestParam("employeeId") String employeeId,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam("month") int month,
            @RequestParam("year") int year);
}
