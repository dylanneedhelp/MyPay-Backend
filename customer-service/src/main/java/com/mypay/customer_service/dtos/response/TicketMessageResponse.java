package com.mypay.customer_service.dtos.response;

import com.mypay.customer_service.entities.enums.SenderType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketMessageResponse {
    private Long id;
    private Long ticketId;
    private String senderId;
    private SenderType senderType;
    private String senderName;
    private String message;
    private LocalDateTime createdAt;
}
