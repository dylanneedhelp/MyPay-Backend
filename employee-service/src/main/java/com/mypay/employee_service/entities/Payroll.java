package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Entity quản lý phiếu lương và sổ cái tính lương chi tiết của nhân viên
@Entity
@Table(name = "payrolls",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_payroll_emp_month_year", columnNames = {"employee_profile_id", "month", "year"})
        },
        indexes = {
                @Index(name = "idx_payroll_month_year", columnList = "month, year"),
                @Index(name = "idx_payroll_status", columnList = "payment_status"),
                @Index(name = "idx_payroll_emp", columnList = "employee_profile_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payroll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_profile_id", nullable = false)
    private EmployeeProfile employeeProfile;

    @Column(name = "month", nullable = false)
    private Integer month;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "base_salary", nullable = false)
    private BigDecimal baseSalary; // Lương cơ bản theo hợp đồng

    @Column(name = "standard_work_days", nullable = false)
    @Builder.Default
    private Integer standardWorkDays = 22;

    @Column(name = "actual_work_days", nullable = false)
    @Builder.Default
    private Double actualWorkDays = 0.0;

    @Column(name = "actual_base_salary", nullable = false)
    @Builder.Default
    private BigDecimal actualBaseSalary = BigDecimal.ZERO; // Lương cơ bản thực tế theo ngày công

    @Column(name = "allowance_amount")
    @Builder.Default
    private BigDecimal allowanceAmount = BigDecimal.ZERO; // Tổng phụ cấp (ăn trưa, chức vụ)

    @Column(name = "kpi_tasks_count")
    @Builder.Default
    private Long kpiTasksCount = 0L; // Số tác vụ hoàn thành (thẩm định / duyệt / giải ngân)

    @Column(name = "kpi_rate")
    @Builder.Default
    private BigDecimal kpiRate = BigDecimal.ZERO; // Đơn giá thưởng KPI mỗi tác vụ

    @Column(name = "kpi_bonus_amount")
    @Builder.Default
    private BigDecimal kpiBonusAmount = BigDecimal.ZERO; // Tổng tiền thưởng KPI

    @Column(name = "gross_salary", nullable = false)
    @Builder.Default
    private BigDecimal grossSalary = BigDecimal.ZERO; // Tổng thu nhập trước khấu trừ

    @Column(name = "insurance_deduction")
    @Builder.Default
    private BigDecimal insuranceDeduction = BigDecimal.ZERO; // Khấu trừ BHXH 10.5%

    @Column(name = "personal_income_tax")
    @Builder.Default
    private BigDecimal personalIncomeTax = BigDecimal.ZERO; // Thuế TNCN tạm tính

    @Column(name = "deduction_amount")
    @Builder.Default
    private BigDecimal deductionAmount = BigDecimal.ZERO; // Tổng giảm trừ (BHXH + Thuế + Khác)

    @Column(name = "net_salary", nullable = false)
    @Builder.Default
    private BigDecimal netSalary = BigDecimal.ZERO; // Lương thực nhận chuyển khoản

    @Column(name = "payment_status", nullable = false)
    @Builder.Default
    private String paymentStatus = "PENDING_APPROVAL"; // DRAFT, PENDING_APPROVAL, APPROVED, PAID

    @Column(name = "kpi_details", columnDefinition = "TEXT")
    private String kpiDetails; // Diễn giải công thức và số lượng KPI đạt được

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
