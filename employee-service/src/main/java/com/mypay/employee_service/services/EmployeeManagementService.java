package com.mypay.employee_service.services;

import com.cloudinary.Cloudinary;
import com.mypay.employee_service.Exception.AppException;
import com.mypay.employee_service.Exception.ErrorCode;
import com.mypay.employee_service.clients.IdentityServiceClient;
import com.mypay.employee_service.dtos.request.EmployeeRegisterRequest;
import com.mypay.employee_service.dtos.request.UpdateEmployeeProfileRequest;
import com.mypay.employee_service.entities.AttendanceRecord;
import com.mypay.employee_service.entities.EmployeeProfile;
import com.mypay.employee_service.entities.Payroll;
import com.mypay.employee_service.entities.SalaryPaymentHistory;
import com.mypay.employee_service.dtos.request.EmployeeProfileRequest;
import com.mypay.employee_service.dtos.request.SalaryPaymentRequest;
import com.mypay.employee_service.dtos.response.EmployeeProfileResponse;
import com.mypay.employee_service.dtos.response.SalaryPaymentResponse;
import com.mypay.employee_service.repositories.AttendanceRecordRepository;
import com.mypay.employee_service.repositories.EmployeeProfileRepository;
import com.mypay.employee_service.repositories.PayrollRepository;
import com.mypay.employee_service.repositories.SalaryPaymentHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

// CODE MỚI THÊM: Service quản lý nghiệp vụ nhân sự và kế toán lương
@Service
@RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class EmployeeManagementService {

    private final EmployeeProfileRepository employeeProfileRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final PayrollRepository payrollRepository;
    private final SalaryPaymentHistoryRepository salaryPaymentHistoryRepository;
    private final IdentityServiceClient identityServiceClient;
    private final Cloudinary cloudinary;

    // CODE MỚI THÊM: Admin tạo hồ sơ nhân viên
    @Transactional
    public EmployeeProfileResponse createProfile(EmployeeProfileRequest request) {
        EmployeeRegisterRequest registerReq = EmployeeRegisterRequest.builder()
            .username(request.getUsername())
            .password(request.getPassword())
            .email(request.getEmail())
            .fullName(request.getFullName())
            .role(request.getRole())
            .build();
        
        String accountId;
        try {
            // Lấy token hiện tại từ Request
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            String token = "";
            if (attributes != null) {
                HttpServletRequest req = attributes.getRequest();
                token = req.getHeader("Authorization");
            }

            // Nhận kết quả từ identity-service là ID của account vừa tạo (Nằm trong trường data của ApiResponse)
            var apiResponse = identityServiceClient.registerAccount(token, registerReq);
            if (apiResponse.getCode() != 1000) {
                throw new RuntimeException("Lỗi từ identity-service: " + apiResponse.getMessage());
            }
            accountId = apiResponse.getData();
        } catch (Exception e) {
            // Log lỗi và throw Exception nếu việc tạo tài khoản thất bại
            throw new RuntimeException("Lỗi khi gọi identity-service: " + e.getMessage());
        }

        if (employeeProfileRepository.existsById(accountId)) {
            throw new AppException(ErrorCode.EMPLOYEE_PROFILE_EXISTED);
        }

        EmployeeProfile profile = EmployeeProfile.builder()
                .id(accountId)
                .baseSalary(request.getBaseSalary())
                .department(request.getDepartment())
                .joinDate(request.getJoinDate())
                .role(request.getRole())
                .fullName(request.getFullName())
                .email(request.getEmail())
                .status("Active")
                .bankName(request.getBankName())
                .bankAccountNumber(request.getBankAccountNumber())
                .bankAccountName(request.getBankAccountName() != null ? request.getBankAccountName() : request.getFullName().toUpperCase())
                .build();
                
        employeeProfileRepository.save(profile);
        
        return EmployeeProfileResponse.builder()
                .id(profile.getId())
                .baseSalary(profile.getBaseSalary())
                .department(profile.getDepartment())
                .joinDate(profile.getJoinDate())
                .role(profile.getRole())
                .fullName(profile.getFullName())
                .email(profile.getEmail())
                .status(profile.getStatus())
                .avatar(profile.getAvatar())
                .bankName(profile.getBankName())
                .bankAccountNumber(profile.getBankAccountNumber())
                .bankAccountName(profile.getBankAccountName())
                .build();
    }

    // Lấy danh sách nhân viên
    public List<EmployeeProfileResponse> getAllEmployees() {
        return employeeProfileRepository.findAll().stream()
                .map(profile -> EmployeeProfileResponse.builder()
                        .id(profile.getId())
                        .baseSalary(profile.getBaseSalary())
                        .department(profile.getDepartment())
                        .joinDate(profile.getJoinDate())
                        .role(profile.getRole())
                        .fullName(profile.getFullName())
                        .email(profile.getEmail())
                        .status(profile.getStatus())
                        .avatar(profile.getAvatar())
                        .bankName(profile.getBankName())
                        .bankAccountNumber(profile.getBankAccountNumber())
                        .bankAccountName(profile.getBankAccountName())
                        .build())
                .collect(Collectors.toList());
    }

    // Chỉnh sửa hồ sơ nhân viên
    @Transactional
    public EmployeeProfileResponse updateProfile(String id, UpdateEmployeeProfileRequest request, MultipartFile avatarFile) {
        EmployeeProfile profile = employeeProfileRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        if (request.getFullName() != null && !request.getFullName().isBlank()) profile.setFullName(request.getFullName());
        if (request.getEmail() != null && !request.getEmail().isBlank()) profile.setEmail(request.getEmail());
        if (request.getRole() != null && !request.getRole().isBlank()) profile.setRole(request.getRole());
        if (request.getBaseSalary() != null) profile.setBaseSalary(request.getBaseSalary());
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) profile.setDepartment(request.getDepartment());
        if (request.getJoinDate() != null) profile.setJoinDate(request.getJoinDate());
        if (request.getBankName() != null && !request.getBankName().isBlank()) profile.setBankName(request.getBankName());
        if (request.getBankAccountNumber() != null && !request.getBankAccountNumber().isBlank()) profile.setBankAccountNumber(request.getBankAccountNumber());
        if (request.getBankAccountName() != null && !request.getBankAccountName().isBlank()) profile.setBankAccountName(request.getBankAccountName());

        // Xử lý upload avatar lên Cloudinary nếu có file gửi lên
        MultipartFile fileToUpload = avatarFile != null ? avatarFile : request.getAvatar();
        if (fileToUpload != null && !fileToUpload.isEmpty()) {
            try {
                java.util.Map<String, Object> uploadResult = cloudinary.uploader().upload(
                        fileToUpload.getBytes(),
                        com.cloudinary.utils.ObjectUtils.asMap(
                                "folder", "mypay/employees/avatars",
                                "resource_type", "auto"
                        )
                );
                String avatarUrl = uploadResult.get("secure_url").toString();
                profile.setAvatar(avatarUrl);
                log.info("Uploaded avatar for employee {} successfully: {}", id, avatarUrl);
            } catch (Exception e) {
                log.error("Lỗi upload avatar lên Cloudinary cho employee {}: {}", id, e.getMessage());
                throw new RuntimeException("Không thể upload avatar lên Cloudinary: " + e.getMessage());
            }
        }

        employeeProfileRepository.save(profile);

        return EmployeeProfileResponse.builder()
                .id(profile.getId())
                .baseSalary(profile.getBaseSalary())
                .department(profile.getDepartment())
                .joinDate(profile.getJoinDate())
                .role(profile.getRole())
                .fullName(profile.getFullName())
                .email(profile.getEmail())
                .status(profile.getStatus())
                .avatar(profile.getAvatar())
                .bankName(profile.getBankName())
                .bankAccountNumber(profile.getBankAccountNumber())
                .bankAccountName(profile.getBankAccountName())
                .build();
    }

    // CODE MỚI THÊM: Hàm chấm công (Toggle: Quét lần 1 là Check-in, lần 2 là Check-out)
    @Transactional
    public String scanAttendance(String employeeId) {
        EmployeeProfile employee = employeeProfileRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        Optional<AttendanceRecord> latestRecordOpt = attendanceRecordRepository.findLatestRecordForToday(employeeId, LocalDate.now());

        if (latestRecordOpt.isEmpty() || latestRecordOpt.get().getCheckOutTime() != null) {
            // Trường hợp 1: Chưa chấm công hôm nay HOẶC record gần nhất đã chốt (có cả in và out) -> Tạo check-in mới
            AttendanceRecord newRecord = AttendanceRecord.builder()
                    .employeeProfile(employee)
                    .checkInTime(LocalDateTime.now())
                    .status("PRESENT")
                    .build();
            attendanceRecordRepository.save(newRecord);
            return "CHECK_IN_SUCCESS";
        } else {
            // Trường hợp 2: Có check-in nhưng chưa check-out -> Coi lần quét này là check-out
            AttendanceRecord currentRecord = latestRecordOpt.get();
            currentRecord.setCheckOutTime(LocalDateTime.now());
            attendanceRecordRepository.save(currentRecord);
            return "CHECK_OUT_SUCCESS";
        }
    }

    // CODE MỚI THÊM: Hàm kế toán thực hiện chi trả lương (Mô phỏng chuyển khoản ngoài, không đụng ví)
    @Transactional
    public SalaryPaymentResponse paySalary(SalaryPaymentRequest request) {
        Payroll payroll = payrollRepository.findById(request.getPayrollId())
                .orElseThrow(() -> new AppException(ErrorCode.PAYROLL_NOT_FOUND));

        if ("PAID".equals(payroll.getPaymentStatus())) {
            throw new AppException(ErrorCode.PAYROLL_ALREADY_PAID);
        }

        // Cập nhật trạng thái phiếu lương
        payroll.setPaymentStatus("PAID");
        payrollRepository.save(payroll);

        // Lưu lịch sử giao dịch chi trả (Chuyển khoản thực tế diễn ra ở ngân hàng ngoài)
        SalaryPaymentHistory history = SalaryPaymentHistory.builder()
                .payroll(payroll)
                .accountantId(request.getAccountantId())
                .paidAmount(payroll.getNetSalary())
                .paymentDate(LocalDateTime.now())
                .paymentMethod(request.getPaymentMethod())
                .transactionReference(request.getTransactionReference())
                .build();

        history = salaryPaymentHistoryRepository.save(history);

        return SalaryPaymentResponse.builder()
                .id(history.getId())
                .payrollId(payroll.getId())
                .accountantId(history.getAccountantId())
                .paidAmount(history.getPaidAmount())
                .paymentDate(history.getPaymentDate())
                .paymentMethod(history.getPaymentMethod())
                .transactionReference(history.getTransactionReference())
                .build();
    }
}
