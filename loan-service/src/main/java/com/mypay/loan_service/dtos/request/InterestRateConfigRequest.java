package com.mypay.loan_service.dtos.request;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
@Data
@Builder
@Slf4j
public class InterestRateConfigRequest {
    String tierName;
    BigDecimal minAmount;
    BigDecimal maxAmount;
    Integer minTermMonths;
    Integer maxTermMonths;
    BigDecimal interestRate;

}
