package com.mypay.loan_service.dtos;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformanceStatsDTO {
    private String id; // Để trống để Elasticsearch tự auto-generate
    private String employeeId;
    private String role;
    private String actionType;
    private String referenceId;
    private LocalDateTime actionDate;
}
