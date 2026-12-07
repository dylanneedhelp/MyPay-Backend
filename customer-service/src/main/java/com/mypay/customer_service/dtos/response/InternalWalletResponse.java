package com.mypay.customer_service.dtos.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InternalWalletResponse implements Serializable {
    String id;
    BigDecimal balance;
    BigDecimal frozenBalance;
    String currency;
    String tier;
    String status;
    String customerId;
    String accountId;
    String primaryBankCode;
    String primaryAccountNumber;
    String primaryAccountName;
    String customerName;
    String phoneNumber;
}