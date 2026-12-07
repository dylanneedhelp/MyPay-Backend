package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

// Entity quản lý hợp đồng lương và cấu trúc định mức phụ cấp, KPI của nhân viên
@Entity
@Table(name = "salary_contracts", indexes = {
        @Index(name = "idx_salcon_emp_status", columnList = "employee_profile_id, status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryContract {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_profile_id", nullable = false)
    private EmployeeProfile employeeProfile;

    @Column(name = "base_salary", nullable = false)
    private BigDecimal baseSalary;

    @Column(name = "position_allowance")
    @Builder.Default
    private BigDecimal positionAllowance = BigDecimal.ZERO; // Phụ cấp trách nhiệm / chức danh

    @Column(name = "lunch_allowance")
    @Builder.Default
    private BigDecimal lunchAllowance = new BigDecimal("730000"); // Phụ cấp ăn trưa định mức

    @Column(name = "kpi_rate_per_task")
    @Builder.Default
    private BigDecimal kpiRatePerTask = new BigDecimal("50000"); // Đơn giá thưởng KPI mỗi nghiệp vụ

    @Column(name = "insurance_contribution_rate")
    @Builder.Default
    private BigDecimal insuranceContributionRate = new BigDecimal("0.105"); // 10.5% BHXH, BHYT, BHTN

    @Column(name = "standard_work_days")
    @Builder.Default
    private Integer standardWorkDays = 22; // Ngày công chuẩn trong tháng

    @Column(name = "contract_type")
    @Builder.Default
    private String contractType = "FULL_TIME"; // FULL_TIME, PROBATION, PART_TIME

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "status", nullable = false)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, EXPIRED, TERMINATED
}
