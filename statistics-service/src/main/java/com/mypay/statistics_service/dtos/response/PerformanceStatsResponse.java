package com.mypay.statistics_service.dtos.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PerformanceStatsResponse {
    String employeeId;
    String role;
    String actionType;
    String referenceId;
    LocalDateTime actionDate;
}
