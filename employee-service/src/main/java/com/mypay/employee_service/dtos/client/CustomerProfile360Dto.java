package com.mypay.employee_service.dtos.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerProfile360Dto {
    private String customerId;
    private String accountId;
    private String address;
    private LocalDate dob;
    private String avatarUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String phoneNumber;
    private String fullName;
    private String gender;

    // Wallet info
    private String walletId;
    private String walletStatus;
    private String walletCurrency;
    private BigDecimal walletBalance;
    private String walletTier;
    private BigDecimal walletFrozenBalance;

    // KYC info
    private String kycPrfId;
    private String statusKycPrf;
    private String idCardNumberKycPrf;
    private String frontImageUrlKycPrf;
    private String backImageUrlKycPrf;
    private String rejectionReasonKycPrf;
    private LocalDateTime verifiedAtKycPrf;
    private String faceVideoUrlKycPrf;

    // Linked banks
    private List<LinkedBankDto> linkedBankAccounts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LinkedBankDto {
        private String linkBankAccountId;
        private String linkBankAccountBankCode;
        private String linkBankAccountAccountNumber;
        private String linkBankAccountAccountName;
        private boolean linkBankAccountIsPrimary;
        private LocalDateTime linkBankAccountLinkedAt;
    }
}
