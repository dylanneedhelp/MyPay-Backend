package com.mypay.employee_service.dtos.response;

import jakarta.persistence.Column;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EmployeeProfileResponse {
    String id;
    BigDecimal baseSalary;
    String department;
    LocalDate joinDate;
    String fullName;
    String email;
    String role;
    String status;
    String avatar;
    String bankName;
    String bankAccountNumber;
    String bankAccountName;
}
