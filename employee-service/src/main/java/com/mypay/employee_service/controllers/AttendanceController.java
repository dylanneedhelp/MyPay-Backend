package com.mypay.employee_service.controllers;

import com.mypay.employee_service.dtos.CustomPrincipal;
import com.mypay.employee_service.dtos.request.AttendanceCheckInRequest;
import com.mypay.employee_service.dtos.request.AttendanceCheckOutRequest;
import com.mypay.employee_service.dtos.request.AttendanceLeaveRequest;
import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.dtos.response.AttendanceRecordResponse;
import com.mypay.employee_service.dtos.response.AttendanceSummaryResponse;
import com.mypay.employee_service.dtos.response.AttendanceTodayResponse;
import com.mypay.employee_service.services.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/employees/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // Check-in hằng ngày
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PostMapping("/check-in")
    public ResponseEntity<ApiResponse<AttendanceRecordResponse>> checkIn(
            @RequestBody(required = false) AttendanceCheckInRequest request,
            Authentication authentication) {
        String employeeId = resolveEmployeeId(request != null ? request.getEmployeeId() : null, authentication);
        return ResponseEntity.ok(ApiResponse.<AttendanceRecordResponse>builder()
                .code(200)
                .message("Điểm danh vào ca thành công!")
                .data(attendanceService.checkIn(employeeId, request))
                .build());
    }

    // Check-out hằng ngày
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PostMapping("/check-out")
    public ResponseEntity<ApiResponse<AttendanceRecordResponse>> checkOut(
            @RequestBody(required = false) AttendanceCheckOutRequest request,
            Authentication authentication) {
        String employeeId = resolveEmployeeId(request != null ? request.getEmployeeId() : null, authentication);
        return ResponseEntity.ok(ApiResponse.<AttendanceRecordResponse>builder()
                .code(200)
                .message("Điểm danh ra ca thành công!")
                .data(attendanceService.checkOut(employeeId, request))
                .build());
    }

    // Quét thẻ / QR toggle (In hoặc Out)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PostMapping("/scan")
    public ResponseEntity<ApiResponse<String>> scanAttendance(
            @RequestParam(required = false) String employeeId,
            Authentication authentication) {
        String empId = resolveEmployeeId(employeeId, authentication);
        String result = attendanceService.scanToggle(empId);
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(200)
                .message(result.contains("IN") ? "Đã ghi nhận Check-in!" : "Đã ghi nhận Check-out!")
                .data(result)
                .build());
    }

    // Lấy mã QR động cho trạm Kiosk văn phòng (Public - tự động đổi sau 60s hoặc sau mỗi lần quét)
    @GetMapping("/daily-qr")
    public ResponseEntity<ApiResponse<com.mypay.employee_service.dtos.response.DailyQrResponse>> getDailyQr() {
        return ResponseEntity.ok(ApiResponse.<com.mypay.employee_service.dtos.response.DailyQrResponse>builder()
                .code(200)
                .message("Lấy mã QR chấm công động thành công")
                .data(attendanceService.generateRollingQrToken())
                .build());
    }

    // Nhân viên quét mã QR động của văn phòng (Mã đổi ngay lập tức chống gian lận)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PostMapping("/scan-dynamic-qr")
    public ResponseEntity<ApiResponse<AttendanceRecordResponse>> scanDynamicQr(
            @RequestBody @Valid com.mypay.employee_service.dtos.request.ScanQrRequest request,
            Authentication authentication) {
        String employeeId = resolveEmployeeId(null, authentication);
        return ResponseEntity.ok(ApiResponse.<AttendanceRecordResponse>builder()
                .code(200)
                .message("Quét mã QR chấm công thành công!")
                .data(attendanceService.scanDynamicQr(employeeId, request))
                .build());
    }

    // Sinh dữ liệu chấm công mẫu phục vụ kiểm thử hệ thống
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    @PostMapping("/seed-data")
    public ResponseEntity<ApiResponse<Integer>> seedAttendanceData(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        int count = attendanceService.seedAttendanceData(m, y);
        return ResponseEntity.ok(ApiResponse.<Integer>builder()
                .code(200)
                .message(String.format("Đã sinh thành công %d bản ghi chấm công thực tế cho tháng %02d/%d!", count, m, y))
                .data(count)
                .build());
    }

    // Đăng ký nghỉ phép
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PostMapping("/leave")
    public ResponseEntity<ApiResponse<String>> submitLeave(
            @RequestBody @Valid AttendanceLeaveRequest request,
            Authentication authentication) {
        String empId = resolveEmployeeId(request.getEmployeeId(), authentication);
        attendanceService.submitLeave(empId, request);
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(200)
                .message("Đăng ký nghỉ phép thành công!")
                .data("SUCCESS")
                .build());
    }

    // Trạng thái chấm công hôm nay của cá nhân
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @GetMapping("/today")
    public ResponseEntity<ApiResponse<AttendanceTodayResponse>> getTodayAttendance(
            @RequestParam(required = false) String employeeId,
            Authentication authentication) {
        String empId = resolveEmployeeId(employeeId, authentication);
        return ResponseEntity.ok(ApiResponse.<AttendanceTodayResponse>builder()
                .code(200)
                .message("Lấy trạng thái chấm công hôm nay thành công")
                .data(attendanceService.getTodayAttendance(empId))
                .build());
    }

    // Lịch sử chấm công cá nhân theo tháng
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @GetMapping("/my-history")
    public ResponseEntity<ApiResponse<List<AttendanceRecordResponse>>> getMyHistory(
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication authentication) {
        String empId = resolveEmployeeId(employeeId, authentication);
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<List<AttendanceRecordResponse>>builder()
                .code(200)
                .message("Lấy lịch sử chấm công thành công")
                .data(attendanceService.getMonthlyHistory(empId, m, y))
                .build());
    }

    // Bảng tổng hợp công cá nhân của chính mình
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT', 'APPRAISER', 'APPROVER')")
    @GetMapping("/my-summary")
    public ResponseEntity<ApiResponse<AttendanceSummaryResponse>> getMySummary(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication authentication) {
        String empId = resolveEmployeeId(null, authentication);
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<AttendanceSummaryResponse>builder()
                .code(200)
                .message("Lấy thông tin chấm công cá nhân thành công")
                .data(attendanceService.getMySummary(empId, m, y))
                .build());
    }

    // Bảng tổng hợp công tháng (Chỉ Admin / Kế Toán vận hành)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<List<AttendanceSummaryResponse>>> getMonthlySummary(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String department) {
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<List<AttendanceSummaryResponse>>builder()
                .code(200)
                .message("Lấy bảng tổng hợp công tháng thành công")
                .data(attendanceService.getMonthlySummary(m, y, department))
                .build());
    }

    // Nhật ký chấm công chi tiết theo ngày (Chỉ Admin / Kế Toán vận hành)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    @GetMapping("/logs")
    public ResponseEntity<ApiResponse<List<AttendanceRecordResponse>>> getDetailedLogs(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String employeeId) {
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<List<AttendanceRecordResponse>>builder()
                .code(200)
                .message("Lấy nhật ký chấm công chi tiết thành công")
                .data(attendanceService.getDetailedLogs(m, y, department, employeeId))
                .build());
    }

    private String resolveEmployeeId(String paramEmpId, Authentication authentication) {
        if (paramEmpId != null && !paramEmpId.isBlank()) {
            return paramEmpId;
        }
        if (authentication != null && authentication.getPrincipal() instanceof CustomPrincipal principal) {
            return principal.getAccountId();
        }
        return null;
    }
}
