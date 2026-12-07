package com.mypay.payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionDetailResponse {
    private String transactionId;
    private String transactionType;
    private String recipientName;
    private String recipientPhone;
    private BigDecimal amount;
    private String message;
    private LocalDateTime createdAt;
    private String sourceName;
    private String destinationName;
}