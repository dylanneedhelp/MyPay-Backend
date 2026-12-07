package com.mypay.payment_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletResponse {
    private String id;
    private String accountId;
    private String customerName;
    private BigDecimal balance;
    private String primaryBankCode;
    private String primaryAccountName;
    private String primaryAccountNumber;
    private String phoneNumber;
}