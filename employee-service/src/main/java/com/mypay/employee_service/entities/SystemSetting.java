package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// Bảng lưu trữ cấu hình tham số động của toàn hệ thống MyPay
@Entity
@Table(name = "system_settings", indexes = {
        @Index(name = "idx_sysset_key", columnList = "setting_key", unique = true),
        @Index(name = "idx_sysset_group", columnList = "setting_group")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Khóa định danh duy nhất của tham số (ví dụ: WALLET_DEFAULT_LIMIT)
    @Column(name = "setting_key", nullable = false, unique = true, length = 100)
    private String settingKey;

    // Giá trị lưu trữ dưới dạng chuỗi (được parse theo valueType)
    @Column(name = "setting_value", nullable = false, columnDefinition = "TEXT")
    private String settingValue;

    // Phân nhóm nghiệp vụ
    @Enumerated(EnumType.STRING)
    @Column(name = "setting_group", nullable = false, length = 50)
    private SettingGroup settingGroup;

    // Kiểu dữ liệu tham số để giao diện render input và validate chuẩn
    @Enumerated(EnumType.STRING)
    @Column(name = "value_type", nullable = false, length = 50)
    private SettingValueType valueType;

    // Tên hiển thị thân thiện trên giao diện quản trị
    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    // Mô tả chi tiết mục đích và ý nghĩa tài chính của tham số
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // Tên đăng nhập của Admin thực hiện cập nhật gần nhất
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    // Thời điểm cập nhật gần nhất
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
