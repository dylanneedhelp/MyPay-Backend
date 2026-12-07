package com.mypay.employee_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SalaryPaymentRequest {
    @NotNull(message = "Payroll ID is required")
    Long payrollId;

    @NotBlank(message = "Accountant ID is required")
    String accountantId;

    @NotBlank(message = "Payment method is required")
    String paymentMethod;

    String transactionReference;
}
