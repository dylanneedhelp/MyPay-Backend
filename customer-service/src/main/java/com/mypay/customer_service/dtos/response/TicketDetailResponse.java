package com.mypay.customer_service.dtos.response;

import com.mypay.customer_service.entities.enums.TicketCategory;
import com.mypay.customer_service.entities.enums.TicketPriority;
import com.mypay.customer_service.entities.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketDetailResponse {
    private Long id;
    private String ticketCode;
    private String accountId;
    private String customerName;
    private String customerPhone;
    private String customerAvatar;
    private TicketCategory category;
    private TicketPriority priority;
    private TicketStatus status;
    private String subject;
    private String description;
    private String assignedTo;
    private String resolutionNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;
    private List<TicketMessageResponse> messages;
}
