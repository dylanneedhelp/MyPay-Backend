package com.mypay.payment_service.dtos.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionResponse {
    private String transactionId;
    private BigDecimal amount;
    private String transactionType; // TOP_UP, WITHDRAW, LOAN_DISBURSEMENT, LOAN_REPAYMENT
    private String status;          // SUCCESS, PENDING, FAILED
    private String message;
    private LocalDateTime createdAt;
    private BigDecimal postBalance;
    private BigDecimal preBalance;
}