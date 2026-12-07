package com.mypay.employee_service.controllers;

import com.mypay.employee_service.dtos.request.EmployeeProfileRequest;
import com.mypay.employee_service.dtos.request.SalaryPaymentRequest;
import com.mypay.employee_service.dtos.request.UpdateEmployeeProfileRequest;
import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.dtos.response.EmployeeProfileResponse;
import com.mypay.employee_service.dtos.response.SalaryPaymentResponse;
import com.mypay.employee_service.services.EmployeeManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeManagementService employeeService;

    // CODE MỚI THÊM: API cho Admin tạo hồ sơ nhân viên
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping("/profile")
    public ResponseEntity<ApiResponse<EmployeeProfileResponse>> createProfile(@RequestBody @Valid EmployeeProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.<EmployeeProfileResponse>builder()
                .code(200)
                .message("Employee profile created successfully")
                .data(employeeService.createProfile(request))
                .build());
    }

    // CODE MỚI THÊM: Lấy danh sách nhân viên
    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<EmployeeProfileResponse>>> getAllEmployees() {
        return ResponseEntity.ok(ApiResponse.<List<EmployeeProfileResponse>>builder()
                .code(200)
                .message("Fetched employees successfully")
                .data(employeeService.getAllEmployees())
                .build());
    }

    // CODE MỚI THÊM: Cập nhật hồ sơ
    // CODE MỚI THÊM: Cập nhật hồ sơ (hỗ trợ multipart/form-data có upload avatar)
    @PreAuthorize("hasAnyAuthority('ADMIN', 'APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PutMapping(value = "/{employeeId}/profile", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_JSON_VALUE, MediaType.ALL_VALUE})
    public ResponseEntity<ApiResponse<EmployeeProfileResponse>> updateProfile(
            @PathVariable String employeeId,
            @ModelAttribute UpdateEmployeeProfileRequest request,
            @RequestParam(value = "avatar", required = false) org.springframework.web.multipart.MultipartFile avatarFile) {
        return ResponseEntity.ok(ApiResponse.<EmployeeProfileResponse>builder()
                .code(200)
                .message("Employee profile updated successfully")
                .data(employeeService.updateProfile(employeeId, request, avatarFile))
                .build());
    }

    // CODE MỚI THÊM: API cho nhân viên chấm công (quét thẻ)
    @PreAuthorize("hasAnyAuthority('APPRAISER', 'APPROVER', 'ACCOUNTANT')")
    @PostMapping("/{employeeId}/scan")
    public ResponseEntity<ApiResponse<String>> scanAttendance(@PathVariable String employeeId) {
        String result = employeeService.scanAttendance(employeeId);
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(200)
                .message(result.equals("CHECK_IN_SUCCESS") ? "Checked in successfully" : "Checked out successfully")
                .data(result)
                .build());
    }


    // CODE MỚI THÊM: API cho kế toán thực hiện trả lương (Mô phỏng chuyển khoản)
    @PreAuthorize("hasAuthority('ACCOUNTANT')")
    @PostMapping("/pay-salary")
    public ResponseEntity<ApiResponse<SalaryPaymentResponse>> paySalary(@RequestBody @Valid SalaryPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.<SalaryPaymentResponse>builder()
                .code(200)
                .message("Salary paid successfully")
                .data(employeeService.paySalary(request))
                .build());
    }
}
