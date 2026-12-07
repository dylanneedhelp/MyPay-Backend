package com.mypay.loan_service.dtos.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DecisionRequest {
    @NotNull
    private Boolean isApproved;
    private String rejectionReason; // Chỉ bắt buộc nếu từ chối (isApproved = false)
}