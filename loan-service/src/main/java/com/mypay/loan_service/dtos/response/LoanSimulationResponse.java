package com.mypay.loan_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanSimulationResponse {
    private BigDecimal principalAmount;
    private Integer termMonths;
    private BigDecimal interestRate; // % / năm
    private String interestMethod;
    private BigDecimal monthlyPaymentFirstMonth; // Dùng cho Reducing Balance (Tháng 1 đóng cao nhất)
    private BigDecimal monthlyPaymentFixed;      // Dùng cho Flat Rate (Đóng cố định hàng tháng)
    private BigDecimal totalInterest;
    private BigDecimal totalRepayment;

    private List<SimulationInstallmentDto> schedule;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimulationInstallmentDto {
        private Integer installmentNumber;
        private String dueDate;
        private BigDecimal principalDue;
        private BigDecimal interestDue;
        private BigDecimal totalDue;
        private BigDecimal remainingPrincipal;
    }
}
