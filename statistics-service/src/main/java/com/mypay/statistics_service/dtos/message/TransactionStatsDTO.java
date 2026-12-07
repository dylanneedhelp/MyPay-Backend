package com.mypay.statistics_service.dtos.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TransactionStatsDTO {
    private String transactionId;
    private String referenceId;
    private String transactionType;
    private BigDecimal amount;
    private BigDecimal feeAmount;
    private String status;
    private LocalDateTime createdAt;
}
