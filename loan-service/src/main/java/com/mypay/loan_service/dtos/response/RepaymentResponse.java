package com.mypay.loan_service.dtos.response;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class RepaymentResponse {
    private String transactionId;
    private String message;
    private BigDecimal amount;
    private String destinationName;
}