package com.mypay.employee_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerSummaryResponse {
    private String accountId;
    private String customerId;
    private String username;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String avatar;
    private String accountStatus; // ACTIVE, PENDING, BANNED, LOCKED

    @com.fasterxml.jackson.annotation.JsonProperty("isLocked")
    private boolean isLocked;

    private String kycStatus; // APPROVED, PENDING, REJECTED, UNVERIFIED
    private BigDecimal walletBalance;
    private String walletStatus;
    private String idCardNumber;
    private LocalDateTime createdAt;
}
