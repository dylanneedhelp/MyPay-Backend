package com.mypay.customer_service.entities;

import com.mypay.customer_service.entities.enums.SenderType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_messages", indexes = {
        @Index(name = "idx_messages_ticket_id", columnList = "ticket_id")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "ticket_id", nullable = false)
    Long ticketId;

    @Column(name = "sender_id", nullable = false, length = 100)
    String senderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender_type", nullable = false, length = 20)
    SenderType senderType;

    @Column(name = "sender_name")
    String senderName;

    @Column(name = "message", columnDefinition = "TEXT", nullable = false)
    String message;

    @Column(name = "created_at", nullable = false)
    LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
