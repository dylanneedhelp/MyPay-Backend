package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChartDataResponse {
    private String label; // e.g., "2026-09-01" or "Active"
    private Long value;   // e.g., 15 (users) or 50 (loans)
}
