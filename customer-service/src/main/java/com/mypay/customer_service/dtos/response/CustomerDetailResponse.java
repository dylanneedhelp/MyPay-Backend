package com.mypay.customer_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDetailResponse {
    private String customerId;
    private String accountId;
    private String fullName;
    private String phoneNumber;
    private String address;
    private LocalDate dob;
    private String gender;
    private String avatarUrl;
    private BigDecimal walletBalance;
    private String walletStatus;
    private String kycStatus; // APPROVED, PENDING, REJECTED, UNVERIFIED
    private String idCardNumber;
    private LocalDateTime createdAt;
}
