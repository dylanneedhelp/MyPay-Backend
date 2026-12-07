package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateEmployeeProfileRequest {

    @NotBlank(message = "Email is required")
    String email;

    @NotBlank(message = "Full name is required")
    String fullName;

    @NotNull(message = "Base salary is required")
    BigDecimal baseSalary;

    @NotBlank(message = "Department is required")
    String department;

    @NotBlank(message = "Role is required")
    String role; // Role để Admin gán cho nhân viên (APPRAISER, APPROVER, ACCOUNTANT)

    @NotNull(message = "Join date is required")
    LocalDate joinDate;

    String bankName;
    String bankAccountNumber;
    String bankAccountName;

    MultipartFile avatar;
}
