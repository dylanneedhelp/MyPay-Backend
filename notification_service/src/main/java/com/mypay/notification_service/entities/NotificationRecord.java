package com.mypay.notification_service.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_records", indexes = {
        @Index(name = "idx_noti_account_id", columnList = "account_id")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(name = "account_id", nullable = false)
    String accountId; // Gửi cho ai

    @Column(nullable = false)
    String title; // Tiêu đề (VD: Biến động số dư)

    @Column(columnDefinition = "TEXT", nullable = false)
    String message; // Nội dung

    @Column(name = "is_read")
    @Builder.Default
    Boolean isRead = false; // Đã đọc hay chưa (cho App)

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    LocalDateTime createdAt;
}