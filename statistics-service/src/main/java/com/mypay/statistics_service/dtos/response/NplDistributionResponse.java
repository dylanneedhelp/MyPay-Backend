package com.mypay.statistics_service.dtos.response;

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
public class NplDistributionResponse {
    private long totalLoans;
    private BigDecimal totalOutstanding;
    private long nplLoans;
    private BigDecimal nplAmount;
    private Double nplRatio; // Tỷ lệ % nợ xấu (NPL Rate)
    private String riskAssessment; // AN TOÀN / CẢNH BÁO / BÁO ĐỘNG
    private String recommendation;
    private List<DebtGroupDetail> groups;
}
