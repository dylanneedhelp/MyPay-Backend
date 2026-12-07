package com.mypay.payment_service.dtos.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionFilterRequest {
    private String keyword;          // Tìm theo transactionId, referenceId (Loan ID), customerWalletId
    private String transactionType;  // TOP_UP, WITHDRAW, LOAN_DISBURSEMENT, LOAN_REPAYMENT, TRANSFER
    private String status;           // SUCCESS, PENDING, FAILED
    private String fromDate;         // yyyy-MM-dd hoặc ISO
    private String toDate;           // yyyy-MM-dd hoặc ISO
    @Builder.Default
    private Integer page = 0;
    @Builder.Default
    private Integer size = 20;
}
