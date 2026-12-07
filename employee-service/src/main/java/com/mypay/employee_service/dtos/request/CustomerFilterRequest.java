package com.mypay.employee_service.dtos.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerFilterRequest {
    private String search;
    private String kycStatus;
    private String accountStatus;
}
