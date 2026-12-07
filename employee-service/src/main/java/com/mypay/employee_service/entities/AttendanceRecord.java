package com.mypay.employee_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Entity quản lý bản ghi điểm danh và tính giờ công (hỗ trợ nhiều phiên trong ngày)
@Entity
@Table(name = "attendance_records", indexes = {
        @Index(name = "idx_att_emp_date", columnList = "employee_profile_id, attendance_date"),
        @Index(name = "idx_att_date", columnList = "attendance_date"),
        @Index(name = "idx_att_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_profile_id", nullable = false)
    private EmployeeProfile employeeProfile;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "check_in_time")
    private LocalDateTime checkInTime; // Giờ vào đầu tiên trong ngày

    @Column(name = "check_out_time")
    private LocalDateTime checkOutTime; // Giờ ra cuối cùng trong ngày

    @Column(name = "work_hours")
    @Builder.Default
    private Double workHours = 0.0; // Tổng số giờ làm việc thực tế ở công ty (cộng dồn các phiên)

    @Column(name = "late_minutes")
    @Builder.Default
    private Integer lateMinutes = 0; // Số phút đi muộn (so với 08:30 của lần vào đầu tiên)

    @Column(name = "early_leave_minutes")
    @Builder.Default
    private Integer earlyLeaveMinutes = 0; // Số phút về sớm (so với 17:30 của lần ra cuối cùng)

    @Column(name = "attendance_type")
    @Builder.Default
    private String attendanceType = "WORK"; // WORK, ANNUAL_LEAVE, SICK_LEAVE, UNPAID_LEAVE, HOLIDAY

    @Column(name = "status")
    @Builder.Default
    private String status = "ON_TIME"; // ON_TIME, LATE, EARLY_LEAVE, LATE_AND_EARLY, ON_LEAVE, ABSENT

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @OneToMany(mappedBy = "attendanceRecord", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<AttendancePunch> punches = new ArrayList<>();
}
