package com.mypay.employee_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollResponse {
    private Long id;
    private String employeeId;
    private String employeeName;
    private String avatar;
    private String department;
    private String role;
    private Integer month;
    private Integer year;
    private Integer standardWorkDays;
    private Double actualWorkDays;
    private BigDecimal baseSalary;
    private BigDecimal actualBaseSalary;
    private BigDecimal allowanceAmount;
    private Long kpiTasksCount;
    private BigDecimal kpiRate;
    private BigDecimal kpiBonusAmount;
    private BigDecimal grossSalary;
    private BigDecimal insuranceDeduction;
    private BigDecimal personalIncomeTax;
    private BigDecimal deductionAmount;
    private BigDecimal netSalary;
    private String paymentStatus; // DRAFT, PENDING_APPROVAL, APPROVED, PAID
    private String kpiDetails;
    private String approvedBy;
    private LocalDateTime approvedAt;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
    private String bankName;           // Ngân hàng nhận lương của nhân viên
    private String bankAccountNumber;  // Số tài khoản
    private String bankAccountName;    // Tên chủ tài khoản
}
