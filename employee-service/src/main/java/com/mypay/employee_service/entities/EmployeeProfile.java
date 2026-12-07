package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDate;

// CODE MỚI THÊM: Entity quản lý hồ sơ nhân viên
@Entity
@Table(name = "employee_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EmployeeProfile {
    @Id
    String id;

    @Column(name = "full_name")
    String fullName;

    @Column(name = "email")
    String email;

    @Column(name = "role")
    String role;

    @Column(name = "status")
    String status;

    @Column(name = "base_salary", nullable = false)
    BigDecimal baseSalary;

    @Column(name = "department", nullable = false)
    String department;

    @Column(name = "join_date", nullable = false)
    LocalDate joinDate;

    @Column(name = "avatar")
    String avatar;

    @Column(name = "bank_name")
    String bankName; // Ví dụ: MB Bank, Vietcombank, Techcombank

    @Column(name = "bank_account_number")
    String bankAccountNumber; // Số tài khoản nhận lương

    @Column(name = "bank_account_name")
    String bankAccountName; // Tên chủ tài khoản nhận lương
}
