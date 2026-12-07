package com.mypay.customer_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicAppealRequest {

    @NotBlank(message = "Tên đăng nhập hoặc SĐT không được để trống")
    private String identifier;

    private String fullName;

    private String phoneNumber;

    private String idCardNumber;

    @NotBlank(message = "Lý do khiếu nại không được để trống")
    private String reason;
}
