package com.mypay.employee_service.controllers;

import com.mypay.employee_service.dtos.CustomPrincipal;
import com.mypay.employee_service.dtos.request.ApprovePayrollRequest;
import com.mypay.employee_service.dtos.request.CalculatePayrollRequest;
import com.mypay.employee_service.dtos.request.SalaryPaymentRequest;
import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.dtos.response.PayrollOverviewResponse;
import com.mypay.employee_service.dtos.response.PayrollResponse;
import com.mypay.employee_service.dtos.response.PerformanceResponse;
import com.mypay.employee_service.services.PayrollService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/employees/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    // 1. Admin tính toán tự động bảng lương tháng (kết hợp KPI thực tế từ CSDL)
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping("/calculate")
    public ResponseEntity<ApiResponse<List<PayrollResponse>>> calculatePayroll(
            @RequestBody @Valid CalculatePayrollRequest request) {
        return ResponseEntity.ok(ApiResponse.<List<PayrollResponse>>builder()
                .code(200)
                .message("Tính toán bảng lương tháng thành công!")
                .data(payrollService.calculateMonthlyPayroll(request))
                .build());
    }

    // 2. Lấy tổng quan bảng lương tháng (Admin & Accountant)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<PayrollOverviewResponse>> getPayrollOverview(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<PayrollOverviewResponse>builder()
                .code(200)
                .message("Lấy dữ liệu bảng lương thành công!")
                .data(payrollService.getPayrollOverview(m, y))
                .build());
    }

    // 3. Chi tiết 1 phiếu lương theo ID
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT', 'APPRAISER', 'APPROVER')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PayrollResponse>> getPayrollById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.<PayrollResponse>builder()
                .code(200)
                .message("Lấy phiếu lương thành công!")
                .data(payrollService.getPayrollById(id))
                .build());
    }

    // 4. Nhân viên xem phiếu lương cá nhân của mình
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT', 'APPRAISER', 'APPROVER')")
    @GetMapping("/my-payslip")
    public ResponseEntity<ApiResponse<PayrollResponse>> getMyPayslip(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication authentication) {
        String empId = null;
        if (authentication != null && authentication.getPrincipal() instanceof CustomPrincipal principal) {
            empId = principal.getAccountId();
        }
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<PayrollResponse>builder()
                .code(200)
                .message("Lấy phiếu lương cá nhân thành công!")
                .data(payrollService.getMyPayslip(empId, m, y))
                .build());
    }

    // 5. Nhân viên xem tổng quan hiệu suất và tiến độ công việc cá nhân
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT', 'APPRAISER', 'APPROVER')")
    @GetMapping("/my-performance")
    public ResponseEntity<ApiResponse<PerformanceResponse>> getMyPerformance(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication authentication) {
        String empId = null;
        if (authentication != null && authentication.getPrincipal() instanceof CustomPrincipal principal) {
            empId = principal.getAccountId();
        }
        int m = month != null ? month : LocalDate.now().getMonthValue();
        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(ApiResponse.<PerformanceResponse>builder()
                .code(200)
                .message("Lấy báo cáo hiệu suất cá nhân thành công!")
                .data(payrollService.getMyPerformance(empId, m, y))
                .build());
    }

    // 6. Admin phê duyệt phiếu lương đơn lẻ
    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<PayrollResponse>> approvePayroll(
            @PathVariable Long id,
            Authentication authentication) {
        String adminName = authentication != null ? authentication.getName() : "ADMIN";
        return ResponseEntity.ok(ApiResponse.<PayrollResponse>builder()
                .code(200)
                .message("Đã phê duyệt phiếu lương thành công!")
                .data(payrollService.approvePayroll(id, adminName))
                .build());
    }

    // 6. Admin phê duyệt toàn bộ bảng lương tháng
    @PreAuthorize("hasAuthority('ADMIN')")
    @PutMapping("/approve-all")
    public ResponseEntity<ApiResponse<Integer>> approveAll(
            @RequestParam int month,
            @RequestParam int year,
            Authentication authentication) {
        String adminName = authentication != null ? authentication.getName() : "ADMIN";
        int count = payrollService.approveAll(month, year, adminName);
        return ResponseEntity.ok(ApiResponse.<Integer>builder()
                .code(200)
                .message(String.format("Đã phê duyệt thành công %d phiếu lương!", count))
                .data(count)
                .build());
    }

    // 7. Kế toán thực hiện chi trả lương (mô phỏng chuyển khoản ngân hàng, lưu audit trail & Sổ Cái)
    @PreAuthorize("hasAuthority('ACCOUNTANT')")
    @PostMapping("/{id}/pay")
    public ResponseEntity<ApiResponse<PayrollResponse>> paySalary(
            @PathVariable Long id,
            @RequestBody(required = false) com.mypay.employee_service.dtos.request.PaySalaryRequest request,
            Authentication authentication) {
        String accountantId = null;
        if (authentication != null && authentication.getPrincipal() instanceof CustomPrincipal principal) {
            accountantId = principal.getAccountId();
        }
        if (accountantId == null) {
            accountantId = authentication != null ? authentication.getName() : "ACCOUNTANT";
        }

        return ResponseEntity.ok(ApiResponse.<PayrollResponse>builder()
                .code(200)
                .message("Đã hoàn tất thanh toán lương và ghi nhận Sổ cái dòng tiền thành công!")
                .data(payrollService.paySalary(id, accountantId, request))
                .build());
    }

    // 8. Xuất bảng lương ra file Excel (.xlsx)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ACCOUNTANT')")
    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportExcel(
            @RequestParam int month,
            @RequestParam int year) throws IOException {
        byte[] excelBytes = payrollService.exportPayrollToExcel(month, year);
        String filename = String.format("Bang_Luong_MyPay_Thang_%02d_%d.xlsx", month, year);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}
