package com.mypay.employee_service.dtos.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerDetailDto {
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
    private String kycStatus;
    private String idCardNumber;
    private LocalDateTime createdAt;
}
