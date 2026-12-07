package com.mypay.customer_service.entities;

import com.mypay.customer_service.entities.enums.TicketCategory;
import com.mypay.customer_service.entities.enums.TicketPriority;
import com.mypay.customer_service.entities.enums.TicketStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Entity
@Table(name = "support_tickets", indexes = {
        @Index(name = "idx_tickets_account_id", columnList = "account_id"),
        @Index(name = "idx_tickets_status", columnList = "status"),
        @Index(name = "idx_tickets_ticket_code", columnList = "ticket_code", unique = true)
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 50)
    String ticketCode;

    @Column(name = "account_id", nullable = false, length = 100)
    String accountId;

    @Column(name = "customer_name")
    String customerName;

    @Column(name = "customer_phone", length = 20)
    String customerPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    TicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    TicketStatus status;

    @Column(name = "subject", nullable = false, length = 255)
    String subject;

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    String description;

    @Column(name = "assigned_to", length = 100)
    String assignedTo;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    String resolutionNote;

    @Column(name = "created_at", nullable = false)
    LocalDateTime createdAt;

    @Column(name = "updated_at")
    LocalDateTime updatedAt;

    @Column(name = "resolved_at")
    LocalDateTime resolvedAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
        if (status == null) {
            status = TicketStatus.OPEN;
        }
        if (priority == null) {
            priority = TicketPriority.MEDIUM;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
        if (status == TicketStatus.RESOLVED && resolvedAt == null) {
            resolvedAt = LocalDateTime.now();
        }
    }
}
