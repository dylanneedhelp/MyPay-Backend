package com.mypay.loan_service.dtos;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanStatsDTO {
    private String loanId;
    private String status;
    private Double amount;
    private String customerId;
    private String actorId;
    private Integer debtGroup;
    private Double outstandingPrincipal;
    private LocalDateTime lastModifiedDate;
}
