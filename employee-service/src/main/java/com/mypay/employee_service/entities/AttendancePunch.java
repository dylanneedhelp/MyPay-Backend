package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// Entity lưu từng lượt quét Vào/Ra (hỗ trợ nhiều phiên trong ngày: vào - ra - vào - ra)
@Entity
@Table(name = "attendance_punches", indexes = {
        @Index(name = "idx_punch_att_rec", columnList = "attendance_record_id"),
        @Index(name = "idx_punch_time", columnList = "punch_time")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendancePunch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attendance_record_id", nullable = false)
    private AttendanceRecord attendanceRecord;

    @Column(name = "punch_type", nullable = false)
    private String punchType; // IN, OUT

    @Column(name = "punch_time", nullable = false)
    private LocalDateTime punchTime;

    @Column(name = "punch_method")
    @Builder.Default
    private String punchMethod = "QR_ROTATING"; // QR_ROTATING, MANUAL_BUTTON, KIOSK

    @Column(name = "note")
    private String note;
}
