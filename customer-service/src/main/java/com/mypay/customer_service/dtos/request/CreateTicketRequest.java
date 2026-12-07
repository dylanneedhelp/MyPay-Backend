package com.mypay.customer_service.dtos.request;

import com.mypay.customer_service.entities.enums.TicketCategory;
import com.mypay.customer_service.entities.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateTicketRequest {

    @NotNull(message = "Danh mục khiếu nại không được để trống")
    private TicketCategory category;

    private TicketPriority priority = TicketPriority.MEDIUM;

    @NotBlank(message = "Tiêu đề khiếu nại không được để trống")
    private String subject;

    @NotBlank(message = "Nội dung mô tả chi tiết không được để trống")
    private String description;
}
