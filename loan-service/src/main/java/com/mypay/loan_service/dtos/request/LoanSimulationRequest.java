package com.mypay.loan_service.dtos.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanSimulationRequest {
    @NotNull(message = "Số tiền vay không được để trống")
    @Min(value = 1000000, message = "Số tiền vay tối thiểu 1,000,000 VND")
    private BigDecimal principalAmount;

    @NotNull(message = "Kỳ hạn vay không được để trống")
    @Min(value = 1, message = "Kỳ hạn tối thiểu 1 tháng")
    private Integer termMonths;

    @Builder.Default
    private String interestMethod = "REDUCING_BALANCE"; // REDUCING_BALANCE, FLAT_RATE
}
