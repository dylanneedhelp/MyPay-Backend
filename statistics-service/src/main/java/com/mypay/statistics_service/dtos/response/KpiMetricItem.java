package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KpiMetricItem {
    private Object value;
    private String note;
    private String trend; // UP, DOWN, NEUTRAL, SAFE, WARNING
    private java.util.List<Double> sparkline; // Dãy 7 giá trị chuỗi thời gian thực tế để vẽ mini chart
}
