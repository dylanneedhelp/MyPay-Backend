package com.mypay.customer_service.dtos.request;

import com.mypay.customer_service.entities.enums.TicketPriority;
import com.mypay.customer_service.entities.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateTicketStatusRequest {

    @NotNull(message = "Trạng thái không được để trống")
    private TicketStatus status;

    private TicketPriority priority;

    private String assignedTo;

    private String resolutionNote;
}
