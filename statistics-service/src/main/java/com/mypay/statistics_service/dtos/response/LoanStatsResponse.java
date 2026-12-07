package com.mypay.statistics_service.dtos.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoanStatsResponse {
    String loanId;
    String status;
    Double amount;
    String customerId;
    String actorId;
    LocalDateTime lastModifiedDate;
}
