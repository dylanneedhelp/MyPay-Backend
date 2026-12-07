package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// Bảng nhật ký kiểm toán ghi vết mọi hành động quản trị nhạy cảm (Audit Trail)
@Entity
@Table(name = "admin_audit_logs", indexes = {
        @Index(name = "idx_audit_created_at", columnList = "created_at"),
        @Index(name = "idx_audit_actor", columnList = "actor_username"),
        @Index(name = "idx_audit_action", columnList = "action")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Tên đăng nhập người thực hiện (ví dụ: admin)
    @Column(name = "actor_username", nullable = false, length = 100)
    private String actorUsername;

    // Vai trò của người thực hiện tại thời điểm thao tác (ADMIN)
    @Column(name = "actor_role", nullable = false, length = 50)
    private String actorRole;

    // Hành động quản trị (UPDATE_SETTING, LOCK_CUSTOMER, UNLOCK_CUSTOMER, ...)
    @Column(name = "action", nullable = false, length = 100)
    private String action;

    // Thực thể bị tác động (SystemSetting, Customer, Payroll, ...)
    @Column(name = "target_entity", nullable = false, length = 100)
    private String targetEntity;

    // Khóa hoặc ID của thực thể bị tác động
    @Column(name = "target_key", length = 255)
    private String targetKey;

    // Giá trị trước khi thay đổi (hỗ trợ Diff log)
    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    // Giá trị mới sau khi thay đổi
    @Column(name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    // Địa chỉ IP của client thực hiện yêu cầu
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    // Lý do hoặc căn cứ quyết định điều hành
    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    // Thời điểm thực hiện
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
