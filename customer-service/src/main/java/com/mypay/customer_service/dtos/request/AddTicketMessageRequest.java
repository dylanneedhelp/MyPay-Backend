package com.mypay.customer_service.dtos.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddTicketMessageRequest {

    @NotBlank(message = "Nội dung tin nhắn không được để trống")
    private String message;
}
