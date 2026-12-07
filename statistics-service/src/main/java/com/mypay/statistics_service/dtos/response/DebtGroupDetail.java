package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DebtGroupDetail {
    private Integer debtGroup;
    private String name;
    private String shortName;
    private long count;
    private BigDecimal amount;
    private Double percentage;
    private boolean isNpl;
    private String color;
}
