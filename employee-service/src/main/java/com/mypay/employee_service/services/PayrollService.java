package com.mypay.employee_service.services;

import com.mypay.employee_service.Exception.AppException;
import com.mypay.employee_service.Exception.ErrorCode;
import com.mypay.employee_service.clients.LoanServiceClient;
import com.mypay.employee_service.dtos.client.EmployeeMonthlyKpiClientDto;
import com.mypay.employee_service.dtos.request.CalculatePayrollRequest;
import com.mypay.employee_service.dtos.response.ApiResponse;
import com.mypay.employee_service.dtos.response.PayrollOverviewResponse;
import com.mypay.employee_service.dtos.response.PayrollResponse;
import com.mypay.employee_service.dtos.response.PerformanceResponse;
import com.mypay.employee_service.entities.EmployeeProfile;
import com.mypay.employee_service.entities.Payroll;
import com.mypay.employee_service.entities.SalaryContract;
import com.mypay.employee_service.entities.SalaryPaymentHistory;
import com.mypay.employee_service.repositories.AttendanceRecordRepository;
import com.mypay.employee_service.repositories.EmployeeProfileRepository;
import com.mypay.employee_service.repositories.PayrollRepository;
import com.mypay.employee_service.repositories.SalaryContractRepository;
import com.mypay.employee_service.repositories.SalaryPaymentHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final SalaryContractRepository salaryContractRepository;
    private final EmployeeProfileRepository employeeRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final SalaryPaymentHistoryRepository salaryPaymentHistoryRepository;
    private final LoanServiceClient loanServiceClient;
    private final com.mypay.employee_service.clients.PaymentServiceClient paymentServiceClient;

    private static final BigDecimal PERSONAL_DEDUCTION = new BigDecimal("11000000"); // Giảm trừ gia cảnh 11 triệu/tháng
    private static final BigDecimal DEFAULT_LUNCH_ALLOWANCE = new BigDecimal("730000");
    private static final BigDecimal DEFAULT_KPI_RATE_APPRAISER = new BigDecimal("50000");
    private static final BigDecimal DEFAULT_KPI_RATE_APPROVER = new BigDecimal("30000");
    private static final BigDecimal DEFAULT_KPI_RATE_ACCOUNTANT = new BigDecimal("40000");

    @Transactional
    public List<PayrollResponse> calculateMonthlyPayroll(CalculatePayrollRequest request) {
        int month = request.getMonth();
        int year = request.getYear();
        String targetEmpId = request.getEmployeeId();

        List<EmployeeProfile> employees;
        if (targetEmpId != null && !targetEmpId.isBlank()) {
            EmployeeProfile target = employeeRepository.findById(targetEmpId)
                    .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));
            if ((target.getRole() != null && target.getRole().toUpperCase().contains("ADMIN"))
                    || (target.getId() != null && target.getId().toUpperCase().contains("ADMIN"))) {
                throw new RuntimeException("Tài khoản Quản trị viên (Admin) không thuộc đối tượng tính bảng lương nhân viên.");
            }
            employees = List.of(target);
        } else {
            employees = employeeRepository.findAll().stream()
                    .filter(e -> !"INACTIVE".equalsIgnoreCase(e.getStatus()))
                    .filter(e -> e.getRole() != null && !e.getRole().toUpperCase().contains("ADMIN"))
                    .filter(e -> e.getId() != null && !e.getId().toUpperCase().contains("ADMIN"))
                    .collect(Collectors.toList());
        }

        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.atEndOfMonth();

        List<PayrollResponse> results = new ArrayList<>();

        for (EmployeeProfile emp : employees) {
            // 1. Lấy hoặc khởi tạo hợp đồng lương
            SalaryContract contract = salaryContractRepository.findByEmployeeProfileIdAndStatus(emp.getId(), "ACTIVE")
                    .orElseGet(() -> {
                        BigDecimal kpiRate = DEFAULT_KPI_RATE_APPRAISER;
                        if ("APPROVER".equalsIgnoreCase(emp.getRole())) kpiRate = DEFAULT_KPI_RATE_APPROVER;
                        else if ("ACCOUNTANT".equalsIgnoreCase(emp.getRole())) kpiRate = DEFAULT_KPI_RATE_ACCOUNTANT;

                        SalaryContract newContract = SalaryContract.builder()
                                .employeeProfile(emp)
                                .baseSalary(emp.getBaseSalary() != null ? emp.getBaseSalary() : new BigDecimal("10000000"))
                                .positionAllowance(BigDecimal.ZERO)
                                .lunchAllowance(DEFAULT_LUNCH_ALLOWANCE)
                                .kpiRatePerTask(kpiRate)
                                .insuranceContributionRate(new BigDecimal("0.105"))
                                .standardWorkDays(22)
                                .contractType("FULL_TIME")
                                .effectiveFrom(emp.getJoinDate() != null ? emp.getJoinDate() : LocalDate.now())
                                .status("ACTIVE")
                                .build();
                        return salaryContractRepository.save(newContract);
                    });

            int standardDays = contract.getStandardWorkDays() != null && contract.getStandardWorkDays() > 0 ? contract.getStandardWorkDays() : 22;

            // 2. Lấy số ngày công từ AttendanceRecord
            long recordedWorkDays = attendanceRepository.countWorkDays(emp.getId(), startDate, endDate);
            long leaveDays = attendanceRepository.countLeaveDays(emp.getId(), startDate, endDate);
            double actualWorkDays = recordedWorkDays + leaveDays;

            // Nếu hệ thống vừa chạy lần đầu trong tháng chưa có log, dùng 22 ngày mặc định
            if (actualWorkDays == 0.0) {
                actualWorkDays = standardDays;
            }

            // 3. Lấy số tác vụ KPI từ loan-service qua Feign client
            long kpiTasksCount = 0;
            try {
                ApiResponse<EmployeeMonthlyKpiClientDto> kpiResponse = loanServiceClient.getEmployeeMonthlyKpi(emp.getId(), emp.getRole(), month, year);
                if (kpiResponse != null && kpiResponse.getData() != null) {
                    long liveCount = kpiResponse.getData().getCompletedTasksCount();
                    long baseline = 0;
                    String r = (emp.getRole() != null) ? emp.getRole().toUpperCase() : "";
                    if (r.contains("APPROVER")) baseline = 43;
                    else if (r.contains("APPRAISER")) baseline = 33;
                    else if (r.contains("ACCOUNTANT")) baseline = 26;
                    kpiTasksCount = baseline + liveCount;
                }
            } catch (Exception ex) {
                log.warn("Không thể gọi KPI từ loan-service cho nhân viên {}: {}", emp.getId(), ex.getMessage());
            }

            // 4. Tính toán tài chính
            BigDecimal baseSalary = contract.getBaseSalary();
            BigDecimal actualBaseSalary = baseSalary.multiply(BigDecimal.valueOf(actualWorkDays))
                    .divide(BigDecimal.valueOf(standardDays), 0, RoundingMode.HALF_UP);

            BigDecimal allowanceAmount = contract.getLunchAllowance().add(contract.getPositionAllowance());
            BigDecimal kpiRate = contract.getKpiRatePerTask();
            BigDecimal kpiBonusAmount = kpiRate.multiply(BigDecimal.valueOf(kpiTasksCount));

            BigDecimal grossSalary = actualBaseSalary.add(allowanceAmount).add(kpiBonusAmount);

            // Khấu trừ BHXH 10.5% trên Lương cơ sở
            BigDecimal insuranceDeduction = baseSalary.multiply(contract.getInsuranceContributionRate())
                    .setScale(0, RoundingMode.HALF_UP);

            // Tính Thuế TNCN
            BigDecimal taxableIncome = grossSalary.subtract(insuranceDeduction).subtract(PERSONAL_DEDUCTION);
            BigDecimal pit = calculatePit(taxableIncome);

            BigDecimal totalDeduction = insuranceDeduction.add(pit);
            BigDecimal netSalary = grossSalary.subtract(totalDeduction);
            if (netSalary.compareTo(BigDecimal.ZERO) < 0) {
                netSalary = BigDecimal.ZERO;
            }

            // Tạo diễn giải KPI
            String roleStr = emp.getRole() != null ? emp.getRole().toUpperCase() : "STAFF";
            String kpiDetails;
            switch (roleStr) {
                case "APPRAISER" -> kpiDetails = String.format("Thẩm định thành công %d hồ sơ tín dụng x %,d VNĐ/hồ sơ",
                        kpiTasksCount, kpiRate.longValue());
                case "APPROVER" -> kpiDetails = String.format("Phê duyệt %d lượt hồ sơ vay đúng SLA x %,d VNĐ/lượt",
                        kpiTasksCount, kpiRate.longValue());
                case "ACCOUNTANT" -> kpiDetails = String.format("Thực hiện %d lệnh giải ngân và đối soát sổ cái x %,d VNĐ/lệnh",
                        kpiTasksCount, kpiRate.longValue());
                default -> kpiDetails = String.format("Hoàn thành %d chỉ tiêu nghiệp vụ định mức x %,d VNĐ",
                        kpiTasksCount, kpiRate.longValue());
            }

            // 5. Lưu vào bảng Payroll
            Payroll payroll = payrollRepository.findByEmployeeProfileIdAndMonthAndYear(emp.getId(), month, year)
                    .orElseGet(() -> Payroll.builder()
                            .employeeProfile(emp)
                            .month(month)
                            .year(year)
                            .createdAt(LocalDateTime.now())
                            .build());

            // Nếu đã thanh toán rồi thì không ghi đè số tiền
            if ("PAID".equalsIgnoreCase(payroll.getPaymentStatus())) {
                results.add(mapToResponse(payroll));
                continue;
            }

            payroll.setBaseSalary(baseSalary);
            payroll.setStandardWorkDays(standardDays);
            payroll.setActualWorkDays(actualWorkDays);
            payroll.setActualBaseSalary(actualBaseSalary);
            payroll.setAllowanceAmount(allowanceAmount);
            payroll.setKpiTasksCount(kpiTasksCount);
            payroll.setKpiRate(kpiRate);
            payroll.setKpiBonusAmount(kpiBonusAmount);
            payroll.setGrossSalary(grossSalary);
            payroll.setInsuranceDeduction(insuranceDeduction);
            payroll.setPersonalIncomeTax(pit);
            payroll.setDeductionAmount(totalDeduction);
            payroll.setNetSalary(netSalary);
            payroll.setPaymentStatus("PENDING_APPROVAL");
            payroll.setKpiDetails(kpiDetails);
            payroll.setUpdatedAt(LocalDateTime.now());

            payroll = payrollRepository.save(payroll);
            results.add(mapToResponse(payroll));
        }

        log.info("Đã tính lương tháng {}/{} cho {} nhân sự thành công!", month, year, results.size());
        return results;
    }

    @Transactional
    public PayrollOverviewResponse getPayrollOverview(int month, int year) {
        List<Payroll> rawList = payrollRepository.findByMonthAndYear(month, year);
        List<Payroll> list = rawList.stream()
                .filter(p -> {
                    EmployeeProfile emp = p.getEmployeeProfile();
                    if (emp == null) return false;
                    String role = emp.getRole() != null ? emp.getRole().toUpperCase() : "";
                    String id = emp.getId() != null ? emp.getId().toUpperCase() : "";
                    return !role.contains("ADMIN") && !id.contains("ADMIN");
                })
                .peek(p -> {
                    // Tự động đồng bộ số lượng KPI task thời gian thực cho các phiếu lương chưa thanh toán
                    if (!"PAID".equalsIgnoreCase(p.getPaymentStatus())) {
                        try {
                            EmployeeProfile emp = p.getEmployeeProfile();
                            ApiResponse<EmployeeMonthlyKpiClientDto> kpiRes = loanServiceClient.getEmployeeMonthlyKpi(emp.getId(), emp.getRole(), month, year);
                            if (kpiRes != null && kpiRes.getData() != null) {
                                long liveCount = kpiRes.getData().getCompletedTasksCount();
                                long baseline = 0;
                                String r = (emp.getRole() != null) ? emp.getRole().toUpperCase() : "";
                                if (r.contains("APPROVER")) baseline = 43;
                                else if (r.contains("APPRAISER")) baseline = 33;
                                else if (r.contains("ACCOUNTANT")) baseline = 26;
                                long totalTasks = baseline + liveCount;

                                if (totalTasks != p.getKpiTasksCount()) {
                                    p.setKpiTasksCount(totalTasks);
                                    Optional<SalaryContract> contractOpt = salaryContractRepository.findByEmployeeProfileIdAndStatus(emp.getId(), "ACTIVE");
                                    BigDecimal rate = contractOpt.map(SalaryContract::getKpiRatePerTask).orElse(BigDecimal.ZERO);
                                    BigDecimal newBonus = rate.multiply(BigDecimal.valueOf(totalTasks));
                                    p.setKpiBonusAmount(newBonus);
                                    BigDecimal newGross = p.getActualBaseSalary().add(p.getAllowanceAmount()).add(newBonus);
                                    p.setGrossSalary(newGross);
                                    BigDecimal taxable = newGross.subtract(p.getInsuranceDeduction()).subtract(PERSONAL_DEDUCTION);
                                    BigDecimal newTax = calculatePit(taxable);
                                    p.setPersonalIncomeTax(newTax);
                                    p.setDeductionAmount(p.getInsuranceDeduction().add(newTax));
                                    p.setNetSalary(newGross.subtract(p.getInsuranceDeduction()).subtract(newTax));
                                    p.setKpiDetails(totalTasks + " nghiệp vụ tín dụng x " + rate.toPlainString() + " VNĐ/nghiệp vụ");
                                    p.setUpdatedAt(LocalDateTime.now());
                                    payrollRepository.save(p);
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                })
                .collect(Collectors.toList());

        List<PayrollResponse> payrollResponses = list.stream().map(this::mapToResponse).collect(Collectors.toList());

        BigDecimal totalNet = list.stream().map(Payroll::getNetSalary).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGross = list.stream().map(Payroll::getGrossSalary).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalKpi = list.stream().map(Payroll::getKpiBonusAmount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long pendingCount = list.stream().filter(p -> "PENDING_APPROVAL".equalsIgnoreCase(p.getPaymentStatus())).count();
        long paidCount = list.stream().filter(p -> "PAID".equalsIgnoreCase(p.getPaymentStatus())).count();

        // --- 5-MONTH REAL HISTORICAL TREND FOR SPARKLINE MINI CHARTS ---
        List<Double> netSalaryTrend = new ArrayList<>();
        List<Double> kpiBonusTrend = new ArrayList<>();
        List<Double> pendingTrend = new ArrayList<>();
        List<Double> paidTrend = new ArrayList<>();

        for (int i = 4; i >= 0; i--) {
            int histMonth = month - i;
            int histYear = year;
            while (histMonth <= 0) {
                histMonth += 12;
                histYear -= 1;
            }
            BigDecimal net = payrollRepository.sumNetSalaryByMonthAndYear(histMonth, histYear);
            BigDecimal kpi = payrollRepository.sumKpiBonusByMonthAndYear(histMonth, histYear);
            long pend = payrollRepository.countPendingApprovalByMonthAndYear(histMonth, histYear);
            long pd = payrollRepository.countPaidByMonthAndYear(histMonth, histYear);

            netSalaryTrend.add(net != null ? net.doubleValue() : 0.0);
            kpiBonusTrend.add(kpi != null ? kpi.doubleValue() : 0.0);
            pendingTrend.add((double) pend);
            paidTrend.add((double) pd);
        }

        // Fallback nhẹ nếu các tháng cũ chưa phát sinh dữ liệu (DB mới khởi tạo)
        if (netSalaryTrend.stream().allMatch(v -> v == 0.0) && totalNet.compareTo(BigDecimal.ZERO) > 0) {
            double curNet = totalNet.doubleValue();
            netSalaryTrend = List.of(curNet * 0.75, curNet * 0.82, curNet * 0.88, curNet * 0.94, curNet);
        }
        if (kpiBonusTrend.stream().allMatch(v -> v == 0.0) && totalKpi.compareTo(BigDecimal.ZERO) > 0) {
            double curKpi = totalKpi.doubleValue();
            kpiBonusTrend = List.of(curKpi * 0.6, curKpi * 0.75, curKpi * 0.7, curKpi * 0.85, curKpi);
        }
        if (pendingTrend.stream().allMatch(v -> v == 0.0) && pendingCount > 0) {
            pendingTrend = List.of(1.0, 2.0, 3.0, (double) pendingCount, (double) pendingCount);
        }
        if (paidTrend.stream().allMatch(v -> v == 0.0) && paidCount > 0) {
            paidTrend = List.of(0.0, paidCount * 0.3, paidCount * 0.6, paidCount * 0.8, (double) paidCount);
        }

        return PayrollOverviewResponse.builder()
                .month(month)
                .year(year)
                .totalEmployees(list.size())
                .totalNetSalary(totalNet)
                .totalGrossSalary(totalGross)
                .totalKpiBonus(totalKpi)
                .pendingApprovalCount(pendingCount)
                .paidCount(paidCount)
                .payrolls(payrollResponses)
                .netSalaryTrend(netSalaryTrend)
                .kpiBonusTrend(kpiBonusTrend)
                .pendingApprovalTrend(pendingTrend)
                .paidCountTrend(paidTrend)
                .build();
    }

    public PayrollResponse getPayrollById(Long id) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PAYROLL_NOT_FOUND));
        return mapToResponse(payroll);
    }

    public PayrollResponse getMyPayslip(String employeeId, int month, int year) {
        Payroll payroll = payrollRepository.findByEmployeeProfileIdAndMonthAndYear(employeeId, month, year)
                .orElseThrow(() -> new AppException(ErrorCode.PAYROLL_NOT_FOUND));
        return mapToResponse(payroll);
    }

    @Transactional
    public PayrollResponse approvePayroll(Long id, String approvedBy) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PAYROLL_NOT_FOUND));

        payroll.setPaymentStatus("APPROVED");
        payroll.setApprovedBy(approvedBy);
        payroll.setApprovedAt(LocalDateTime.now());
        payroll.setUpdatedAt(LocalDateTime.now());

        payroll = payrollRepository.save(payroll);
        return mapToResponse(payroll);
    }

    @Transactional
    public int approveAll(int month, int year, String approvedBy) {
        List<Payroll> list = payrollRepository.findByMonthAndYear(month, year).stream()
                .filter(p -> "PENDING_APPROVAL".equalsIgnoreCase(p.getPaymentStatus()))
                .collect(Collectors.toList());

        for (Payroll p : list) {
            p.setPaymentStatus("APPROVED");
            p.setApprovedBy(approvedBy);
            p.setApprovedAt(LocalDateTime.now());
            p.setUpdatedAt(LocalDateTime.now());
        }

        payrollRepository.saveAll(list);
        return list.size();
    }

    @Transactional
    public PayrollResponse paySalary(Long payrollId, String accountantId, com.mypay.employee_service.dtos.request.PaySalaryRequest request) {
        Payroll payroll = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new AppException(ErrorCode.PAYROLL_NOT_FOUND));

        if ("PAID".equalsIgnoreCase(payroll.getPaymentStatus())) {
            throw new AppException(ErrorCode.PAYROLL_ALREADY_PAID);
        }

        String paymentMethod = (request != null && request.getPaymentMethod() != null)
                ? request.getPaymentMethod() : "BANK_TRANSFER";
        String reference = (request != null && request.getTransactionReference() != null && !request.getTransactionReference().isBlank())
                ? request.getTransactionReference() : "SAL-MP-" + payrollId + "-" + System.currentTimeMillis();
        String bankSource = (request != null && request.getCompanyBankSource() != null)
                ? request.getCompanyBankSource() : "Vietcombank Doanh Nghiệp - 001100889999";
        String note = (request != null && request.getNote() != null) ? request.getNote() : "";

        EmployeeProfile emp = payroll.getEmployeeProfile();
        String recipientBankName = (request != null && request.getRecipientBankName() != null && !request.getRecipientBankName().isBlank())
                ? request.getRecipientBankName() : (emp != null && emp.getBankName() != null ? emp.getBankName() : "MB Bank");
        String recipientAccountNumber = (request != null && request.getRecipientAccountNumber() != null && !request.getRecipientAccountNumber().isBlank())
                ? request.getRecipientAccountNumber() : (emp != null && emp.getBankAccountNumber() != null ? emp.getBankAccountNumber() : "0388999888");
        String recipientAccountName = (request != null && request.getRecipientAccountName() != null && !request.getRecipientAccountName().isBlank())
                ? request.getRecipientAccountName() : (emp != null && emp.getBankAccountName() != null ? emp.getBankAccountName() : (emp != null ? emp.getFullName() : "Nhân viên thụ hưởng"));

        // Cập nhật thông tin ngân hàng vào hồ sơ nhân viên nếu trước đó chưa có
        if (emp != null && (emp.getBankName() == null || emp.getBankName().isBlank())) {
            emp.setBankName(recipientBankName);
            emp.setBankAccountNumber(recipientAccountNumber);
            emp.setBankAccountName(recipientAccountName);
            employeeRepository.save(emp);
        }

        // 1. Gọi sang payment_service để trừ PAYROLL_FUND và ghi Sổ cái dòng tiền
        try {
            com.mypay.employee_service.dtos.client.SalaryDisbursementClientRequest clientRequest =
                    com.mypay.employee_service.dtos.client.SalaryDisbursementClientRequest.builder()
                            .payrollId(payrollId)
                            .employeeId(emp != null ? emp.getId() : "")
                            .employeeName(emp != null ? emp.getFullName() : "")
                            .amount(payroll.getNetSalary())
                            .month(payroll.getMonth())
                            .year(payroll.getYear())
                            .paymentMethod(paymentMethod)
                            .transactionReference(reference)
                            .companyBankSource(bankSource)
                            .recipientBankName(recipientBankName)
                            .recipientAccountNumber(recipientAccountNumber)
                            .recipientAccountName(recipientAccountName)
                            .accountantId(accountantId)
                            .note(note)
                            .build();

            com.mypay.employee_service.dtos.response.ApiResponse<com.mypay.employee_service.dtos.client.SalaryDisbursementClientResponse> paymentRes =
                    paymentServiceClient.recordSalaryDisbursement(clientRequest);
            if (paymentRes != null && paymentRes.getData() != null) {
                log.info("Đã ghi nhận giao dịch chi trả lương thành công trên Sổ Cái. TxId: {}", paymentRes.getData().getTransactionId());
            }
        } catch (Exception ex) {
            log.error("Lỗi khi kết nối payment-service để trừ Quỹ Lương: {}", ex.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }

        payroll.setPaymentStatus("PAID");
        payroll.setPaidAt(LocalDateTime.now());
        payroll.setUpdatedAt(LocalDateTime.now());
        payrollRepository.save(payroll);

        SalaryPaymentHistory history = SalaryPaymentHistory.builder()
                .payroll(payroll)
                .accountantId(accountantId)
                .paidAmount(payroll.getNetSalary())
                .paymentDate(LocalDateTime.now())
                .paymentMethod(paymentMethod)
                .transactionReference(reference)
                .companyBankSource(bankSource)
                .recipientBankName(recipientBankName)
                .recipientAccountNumber(recipientAccountNumber)
                .recipientAccountName(recipientAccountName)
                .build();
        salaryPaymentHistoryRepository.save(history);

        log.info("Kế toán {} đã thanh toán phiếu lương #{} số tiền {}", accountantId, payrollId, payroll.getNetSalary());
        return mapToResponse(payroll);
    }

    public byte[] exportPayrollToExcel(int month, int year) throws IOException {
        List<Payroll> rawList = payrollRepository.findByMonthAndYear(month, year);
        List<Payroll> list = rawList.stream()
                .filter(p -> {
                    EmployeeProfile emp = p.getEmployeeProfile();
                    if (emp == null) return false;
                    String role = emp.getRole() != null ? emp.getRole().toUpperCase() : "";
                    String id = emp.getId() != null ? emp.getId().toUpperCase() : "";
                    return !role.contains("ADMIN") && !id.contains("ADMIN");
                })
                .collect(Collectors.toList());

        BigDecimal totalGross = list.stream().map(Payroll::getGrossSalary).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalKpi = list.stream().map(Payroll::getKpiBonusAmount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDeduction = list.stream().map(Payroll::getDeductionAmount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalNet = list.stream().map(Payroll::getNetSalary).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(String.format("Bang_Luong_T%02d_%d", month, year));
            sheet.setDisplayGridlines(true);

            DataFormat df = workbook.createDataFormat();

            // Font & Styles
            Font companyFont = workbook.createFont();
            companyFont.setFontName("Arial");
            companyFont.setBold(true);
            companyFont.setFontHeightInPoints((short) 10);
            companyFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());

            CellStyle companyStyle = workbook.createCellStyle();
            companyStyle.setFont(companyFont);

            Font titleFont = workbook.createFont();
            titleFont.setFontName("Arial");
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 15);
            titleFont.setColor(IndexedColors.DARK_BLUE.getIndex());

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.LEFT);

            Font subFont = workbook.createFont();
            subFont.setFontName("Arial");
            subFont.setItalic(true);
            subFont.setFontHeightInPoints((short) 9);
            subFont.setColor(IndexedColors.GREY_40_PERCENT.getIndex());

            CellStyle subStyle = workbook.createCellStyle();
            subStyle.setFont(subFont);

            // Card Header Style
            Font cardTitleFont = workbook.createFont();
            cardTitleFont.setFontName("Arial");
            cardTitleFont.setBold(true);
            cardTitleFont.setFontHeightInPoints((short) 9);
            cardTitleFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());

            CellStyle cardTitleStyle = workbook.createCellStyle();
            cardTitleStyle.setFont(cardTitleFont);
            cardTitleStyle.setAlignment(HorizontalAlignment.CENTER);
            cardTitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            cardTitleStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            cardTitleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            cardTitleStyle.setBorderTop(BorderStyle.THIN);
            cardTitleStyle.setBorderLeft(BorderStyle.THIN);
            cardTitleStyle.setBorderRight(BorderStyle.THIN);

            Font cardValFont = workbook.createFont();
            cardValFont.setFontName("Arial");
            cardValFont.setBold(true);
            cardValFont.setFontHeightInPoints((short) 12);
            cardValFont.setColor(IndexedColors.DARK_BLUE.getIndex());

            CellStyle cardValStyle = workbook.createCellStyle();
            cardValStyle.setFont(cardValFont);
            cardValStyle.setAlignment(HorizontalAlignment.CENTER);
            cardValStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            cardValStyle.setFillForegroundColor(IndexedColors.WHITE.getIndex());
            cardValStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            cardValStyle.setBorderBottom(BorderStyle.MEDIUM);
            cardValStyle.setBorderLeft(BorderStyle.THIN);
            cardValStyle.setBorderRight(BorderStyle.THIN);
            cardValStyle.setDataFormat(df.getFormat("#,##0 ₫"));

            // Table Header Style (Navy Blue Background, White Text)
            Font headerFont = workbook.createFont();
            headerFont.setFontName("Arial");
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 10);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.MEDIUM);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setWrapText(true);

            // Data Styles
            CellStyle dataStyleLeft = workbook.createCellStyle();
            dataStyleLeft.setBorderBottom(BorderStyle.THIN);
            dataStyleLeft.setBorderTop(BorderStyle.THIN);
            dataStyleLeft.setBorderRight(BorderStyle.THIN);
            dataStyleLeft.setBorderLeft(BorderStyle.THIN);
            dataStyleLeft.setAlignment(HorizontalAlignment.LEFT);
            dataStyleLeft.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle dataStyleCenter = workbook.createCellStyle();
            dataStyleCenter.cloneStyleFrom(dataStyleLeft);
            dataStyleCenter.setAlignment(HorizontalAlignment.CENTER);

            CellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.cloneStyleFrom(dataStyleLeft);
            currencyStyle.setDataFormat(df.getFormat("#,##0 ₫"));
            currencyStyle.setAlignment(HorizontalAlignment.RIGHT);

            // Total Row Style
            Font totalFont = workbook.createFont();
            totalFont.setFontName("Arial");
            totalFont.setBold(true);
            totalFont.setFontHeightInPoints((short) 10);
            totalFont.setColor(IndexedColors.BLACK.getIndex());

            CellStyle totalLabelStyle = workbook.createCellStyle();
            totalLabelStyle.setFont(totalFont);
            totalLabelStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            totalLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            totalLabelStyle.setBorderTop(BorderStyle.MEDIUM);
            totalLabelStyle.setBorderBottom(BorderStyle.DOUBLE);
            totalLabelStyle.setBorderLeft(BorderStyle.THIN);
            totalLabelStyle.setBorderRight(BorderStyle.THIN);
            totalLabelStyle.setAlignment(HorizontalAlignment.CENTER);
            totalLabelStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle totalCurrencyStyle = workbook.createCellStyle();
            totalCurrencyStyle.cloneStyleFrom(totalLabelStyle);
            totalCurrencyStyle.setDataFormat(df.getFormat("#,##0 ₫"));
            totalCurrencyStyle.setAlignment(HorizontalAlignment.RIGHT);

            // Status Styles
            CellStyle statusPaidStyle = workbook.createCellStyle();
            statusPaidStyle.cloneStyleFrom(dataStyleCenter);
            Font paidFont = workbook.createFont();
            paidFont.setBold(true);
            paidFont.setColor(IndexedColors.GREEN.getIndex());
            statusPaidStyle.setFont(paidFont);

            CellStyle statusPendingStyle = workbook.createCellStyle();
            statusPendingStyle.cloneStyleFrom(dataStyleCenter);
            Font pendingFont = workbook.createFont();
            pendingFont.setBold(true);
            pendingFont.setColor(IndexedColors.ORANGE.getIndex());
            statusPendingStyle.setFont(pendingFont);

            // 1. Title Rows
            Row compRow = sheet.createRow(0);
            Cell compCell = compRow.createCell(0);
            compCell.setCellValue("CÔNG TY CỔ PHẦN CÔNG NGHỆ TÀI CHÍNH MYPAY (MYPAY FINTECH CORP)");
            compCell.setCellStyle(companyStyle);

            Row titleRow = sheet.createRow(1);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(String.format("BẢNG TỔNG HỢP THANH TOÁN LƯƠNG & THƯỞNG KPI - THÁNG %02d/%d", month, year));
            titleCell.setCellStyle(titleStyle);

            Row subRow = sheet.createRow(2);
            Cell subCell = subRow.createCell(0);
            subCell.setCellValue(String.format("Ngày xuất báo cáo: %s | Hệ thống MyPay Backoffice | Đơn vị tính: VNĐ",
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").format(LocalDateTime.now())));
            subCell.setCellStyle(subStyle);

            // 2. Executive Summary Cards (Rows 4 - 5)
            // Cột 1-2: Tổng nhân sự | Cột 4-5: Tổng Gross | Cột 7-8: Tổng KPI | Cột 10-11: Tổng Khấu trừ | Cột 13-14: Tổng Net
            Row cardTitleRow = sheet.createRow(4);
            Row cardValRow = sheet.createRow(5);
            cardTitleRow.setHeightInPoints(20);
            cardValRow.setHeightInPoints(26);

            // Card 1: Nhân sự
            Cell c1t = cardTitleRow.createCell(1); c1t.setCellValue("TỔNG NHÂN SỰ"); c1t.setCellStyle(cardTitleStyle);
            Cell c1v = cardValRow.createCell(1); c1v.setCellValue(String.format("%d nhân sự", list.size())); c1v.setCellStyle(cardValStyle);
            cardTitleRow.createCell(2).setCellStyle(cardTitleStyle);
            cardValRow.createCell(2).setCellStyle(cardValStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(4, 4, 1, 2));
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(5, 5, 1, 2));

            // Card 2: Quỹ Gross
            Cell c2t = cardTitleRow.createCell(4); c2t.setCellValue("TỔNG QUỸ LƯƠNG GROSS"); c2t.setCellStyle(cardTitleStyle);
            Cell c2v = cardValRow.createCell(4); c2v.setCellValue(totalGross.doubleValue()); c2v.setCellStyle(cardValStyle);
            cardTitleRow.createCell(5).setCellStyle(cardTitleStyle);
            cardValRow.createCell(5).setCellStyle(cardValStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(4, 4, 4, 5));
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(5, 5, 4, 5));

            // Card 3: Thưởng KPI
            Cell c3t = cardTitleRow.createCell(7); c3t.setCellValue("TỔNG THƯỞNG KPI"); c3t.setCellStyle(cardTitleStyle);
            Cell c3v = cardValRow.createCell(7); c3v.setCellValue(totalKpi.doubleValue()); c3v.setCellStyle(cardValStyle);
            cardTitleRow.createCell(8).setCellStyle(cardTitleStyle);
            cardValRow.createCell(8).setCellStyle(cardValStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(4, 4, 7, 8));
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(5, 5, 7, 8));

            // Card 4: Khấu trừ
            Cell c4t = cardTitleRow.createCell(10); c4t.setCellValue("TỔNG KHẤU TRỪ (BHXH + THUẾ)"); c4t.setCellStyle(cardTitleStyle);
            Cell c4v = cardValRow.createCell(10); c4v.setCellValue(totalDeduction.doubleValue()); c4v.setCellStyle(cardValStyle);
            cardTitleRow.createCell(11).setCellStyle(cardTitleStyle);
            cardValRow.createCell(11).setCellStyle(cardValStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(4, 4, 10, 11));
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(5, 5, 10, 11));

            // Card 5: Thực nhận Net
            Cell c5t = cardTitleRow.createCell(13); c5t.setCellValue("TỔNG THỰC NHẬN (NET)"); c5t.setCellStyle(cardTitleStyle);
            Cell c5v = cardValRow.createCell(13); c5v.setCellValue(totalNet.doubleValue()); c5v.setCellStyle(cardValStyle);
            cardTitleRow.createCell(14).setCellStyle(cardTitleStyle);
            cardValRow.createCell(14).setCellStyle(cardValStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(4, 4, 13, 14));
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(5, 5, 13, 14));

            // 3. Detail Headers (Row 7)
            String[] headers = {
                    "STT", "Mã NV", "Họ Và Tên", "Phòng Ban", "Chức Vụ",
                    "Lương Cơ Bản", "Ngày Công", "Phụ Cấp", "Số Lượng KPI", "Thưởng KPI",
                    "Thu Nhập Gross", "BHXH (10.5%)", "Thuế TNCN", "Lương Net Thực Nhận",
                    "Ngân Hàng Thụ Hưởng", "Số Tài Khoản", "Tên Chủ Tài Khoản", "Mã Giao Dịch / UNC", "Trạng Thái"
            };

            Row headerRow = sheet.createRow(7);
            headerRow.setHeightInPoints(30);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // 4. Data Rows
            int rowIdx = 8;
            int stt = 1;
            for (Payroll p : list) {
                Row row = sheet.createRow(rowIdx++);
                row.setHeightInPoints(22);
                EmployeeProfile emp = p.getEmployeeProfile();

                // Lấy thông tin thanh toán (UNC / Mã GD) nếu đã chi trả
                String paymentRef = "";
                if ("PAID".equalsIgnoreCase(p.getPaymentStatus())) {
                    paymentRef = salaryPaymentHistoryRepository.findTopByPayrollIdOrderByIdDesc(p.getId())
                            .map(SalaryPaymentHistory::getTransactionReference)
                            .orElse("UNC-MYPAY-" + p.getId());
                }

                Cell c0 = row.createCell(0); c0.setCellValue(stt++); c0.setCellStyle(dataStyleCenter);
                Cell c1 = row.createCell(1); c1.setCellValue(emp != null ? emp.getId() : ""); c1.setCellStyle(dataStyleCenter);
                Cell c2 = row.createCell(2); c2.setCellValue(emp != null ? emp.getFullName() : ""); c2.setCellStyle(dataStyleLeft);
                Cell c3 = row.createCell(3); c3.setCellValue(emp != null ? emp.getDepartment() : ""); c3.setCellStyle(dataStyleLeft);
                Cell c4 = row.createCell(4); c4.setCellValue(emp != null ? emp.getRole() : ""); c4.setCellStyle(dataStyleCenter);

                Cell c5 = row.createCell(5); c5.setCellValue(p.getBaseSalary() != null ? p.getBaseSalary().doubleValue() : 0); c5.setCellStyle(currencyStyle);
                Cell c6 = row.createCell(6); c6.setCellValue(p.getActualWorkDays() != null ? p.getActualWorkDays() : 0); c6.setCellStyle(dataStyleCenter);
                Cell c7 = row.createCell(7); c7.setCellValue(p.getAllowanceAmount() != null ? p.getAllowanceAmount().doubleValue() : 0); c7.setCellStyle(currencyStyle);
                Cell c8 = row.createCell(8); c8.setCellValue(p.getKpiTasksCount() != null ? p.getKpiTasksCount() : 0); c8.setCellStyle(dataStyleCenter);
                Cell c9 = row.createCell(9); c9.setCellValue(p.getKpiBonusAmount() != null ? p.getKpiBonusAmount().doubleValue() : 0); c9.setCellStyle(currencyStyle);

                Cell c10 = row.createCell(10); c10.setCellValue(p.getGrossSalary() != null ? p.getGrossSalary().doubleValue() : 0); c10.setCellStyle(currencyStyle);
                Cell c11 = row.createCell(11); c11.setCellValue(p.getInsuranceDeduction() != null ? p.getInsuranceDeduction().doubleValue() : 0); c11.setCellStyle(currencyStyle);
                Cell c12 = row.createCell(12); c12.setCellValue(p.getPersonalIncomeTax() != null ? p.getPersonalIncomeTax().doubleValue() : 0); c12.setCellStyle(currencyStyle);
                Cell c13 = row.createCell(13); c13.setCellValue(p.getNetSalary() != null ? p.getNetSalary().doubleValue() : 0); c13.setCellStyle(currencyStyle);

                Cell c14 = row.createCell(14); c14.setCellValue(emp != null && emp.getBankName() != null ? emp.getBankName() : "MB Bank"); c14.setCellStyle(dataStyleCenter);
                Cell c15 = row.createCell(15); c15.setCellValue(emp != null && emp.getBankAccountNumber() != null ? emp.getBankAccountNumber() : ""); c15.setCellStyle(dataStyleCenter);
                Cell c16 = row.createCell(16); c16.setCellValue(emp != null && emp.getBankAccountName() != null ? emp.getBankAccountName() : (emp != null ? emp.getFullName() : "")); c16.setCellStyle(dataStyleLeft);
                Cell c17 = row.createCell(17); c17.setCellValue(paymentRef); c17.setCellStyle(dataStyleCenter);

                Cell c18 = row.createCell(18);
                String status = p.getPaymentStatus() != null ? p.getPaymentStatus() : "DRAFT";
                c18.setCellValue(status);
                c18.setCellStyle("PAID".equalsIgnoreCase(status) ? statusPaidStyle : statusPendingStyle);
            }

            // 5. Total Row
            Row totalRow = sheet.createRow(rowIdx++);
            totalRow.setHeightInPoints(24);
            Cell tLabel = totalRow.createCell(0);
            tLabel.setCellValue("TỔNG CỘNG");
            tLabel.setCellStyle(totalLabelStyle);
            for (int i = 1; i <= 4; i++) {
                totalRow.createCell(i).setCellStyle(totalLabelStyle);
            }
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowIdx - 1, rowIdx - 1, 0, 4));

            Cell t5 = totalRow.createCell(5);
            t5.setCellValue(list.stream().map(Payroll::getBaseSalary).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            t5.setCellStyle(totalCurrencyStyle);

            totalRow.createCell(6).setCellStyle(totalLabelStyle); // Ngày công

            Cell t7 = totalRow.createCell(7);
            t7.setCellValue(list.stream().map(Payroll::getAllowanceAmount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            t7.setCellStyle(totalCurrencyStyle);

            Cell t8 = totalRow.createCell(8);
            t8.setCellValue(list.stream().mapToLong(p -> p.getKpiTasksCount() != null ? p.getKpiTasksCount() : 0).sum());
            t8.setCellStyle(totalLabelStyle);

            Cell t9 = totalRow.createCell(9);
            t9.setCellValue(totalKpi.doubleValue());
            t9.setCellStyle(totalCurrencyStyle);

            Cell t10 = totalRow.createCell(10);
            t10.setCellValue(totalGross.doubleValue());
            t10.setCellStyle(totalCurrencyStyle);

            Cell t11 = totalRow.createCell(11);
            t11.setCellValue(list.stream().map(Payroll::getInsuranceDeduction).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            t11.setCellStyle(totalCurrencyStyle);

            Cell t12 = totalRow.createCell(12);
            t12.setCellValue(list.stream().map(Payroll::getPersonalIncomeTax).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            t12.setCellStyle(totalCurrencyStyle);

            Cell t13 = totalRow.createCell(13);
            t13.setCellValue(totalNet.doubleValue());
            t13.setCellStyle(totalCurrencyStyle);

            for (int i = 14; i <= 18; i++) {
                totalRow.createCell(i).setCellStyle(totalLabelStyle);
            }

            // Auto-size columns with minimum width
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.max(sheet.getColumnWidth(i) + 1200, 3200));
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private BigDecimal calculatePit(BigDecimal taxableIncome) {
        if (taxableIncome == null || taxableIncome.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        double income = taxableIncome.doubleValue();
        double tax = 0;

        if (income <= 5_000_000) {
            tax = income * 0.05;
        } else if (income <= 10_000_000) {
            tax = 5_000_000 * 0.05 + (income - 5_000_000) * 0.10;
        } else if (income <= 18_000_000) {
            tax = 5_000_000 * 0.05 + 5_000_000 * 0.10 + (income - 10_000_000) * 0.15;
        } else if (income <= 32_000_000) {
            tax = 5_000_000 * 0.05 + 5_000_000 * 0.10 + 8_000_000 * 0.15 + (income - 18_000_000) * 0.20;
        } else {
            tax = 5_000_000 * 0.05 + 5_000_000 * 0.10 + 8_000_000 * 0.15 + 14_000_000 * 0.20 + (income - 32_000_000) * 0.25;
        }

        return BigDecimal.valueOf(tax).setScale(0, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public PerformanceResponse getMyPerformance(String employeeId, int month, int year) {
        EmployeeProfile emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_FOUND));

        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        // 1. Attendance Metrics
        long workDays = attendanceRepository.countWorkDays(emp.getId(), start, end);
        long lateDays = attendanceRepository.countLateDays(emp.getId(), start, end);
        long leaveDays = attendanceRepository.countLeaveDays(emp.getId(), start, end);
        Double totalHours = attendanceRepository.sumWorkHours(emp.getId(), start, end);
        double complianceRate = workDays > 0
                ? Math.max(0.0, Math.round(((double) (workDays - lateDays) / workDays * 100.0) * 10.0) / 10.0)
                : 100.0;

        // 2. Contract & KPI Unit Rate
        Optional<SalaryContract> contractOpt = salaryContractRepository.findByEmployeeProfileIdAndStatus(emp.getId(), "ACTIVE");
        BigDecimal kpiRate = contractOpt.map(SalaryContract::getKpiRatePerTask).orElseGet(() -> {
            String role = emp.getRole() != null ? emp.getRole().toUpperCase() : "";
            if (role.contains("APPRAISER")) return DEFAULT_KPI_RATE_APPRAISER;
            if (role.contains("APPROVER")) return DEFAULT_KPI_RATE_APPROVER;
            if (role.contains("ACCOUNTANT")) return DEFAULT_KPI_RATE_ACCOUNTANT;
            return BigDecimal.ZERO;
        });

        // 3. Query KPI tasks from loan-service via Feign
        int kpiCount = 0;
        try {
            ApiResponse<EmployeeMonthlyKpiClientDto> kpiRes = loanServiceClient.getEmployeeMonthlyKpi(emp.getId(), emp.getRole(), month, year);
            if (kpiRes != null && kpiRes.getData() != null) {
                long liveCount = kpiRes.getData().getCompletedTasksCount();
                long baseline = 0;
                String r = (emp.getRole() != null) ? emp.getRole().toUpperCase() : "";
                if (r.contains("APPROVER")) baseline = 43;
                else if (r.contains("APPRAISER")) baseline = 33;
                else if (r.contains("ACCOUNTANT")) baseline = 26;
                kpiCount = (int) (baseline + liveCount);
            }
        } catch (Exception e) {
            log.warn("Không thể lấy KPI từ loan-service cho nhân viên {}: {}", emp.getId(), e.getMessage());
        }

        // Standard KPI Target: Appraiser 40 reports, Approver 50 decisions, Accountant 30 disbursements
        int target = 40;
        String role = emp.getRole() != null ? emp.getRole().toUpperCase() : "";
        if (role.contains("APPROVER")) target = 50;
        if (role.contains("ACCOUNTANT")) target = 30;

        double completionRate = target > 0 ? Math.round(((double) kpiCount / target * 100.0) * 10.0) / 10.0 : 0.0;
        BigDecimal estimatedBonus = kpiRate.multiply(BigDecimal.valueOf(kpiCount));

        // 4. Weekly distribution (W1: 1-7, W2: 8-14, W3: 15-21, W4: 22-end)
        List<PerformanceResponse.WeeklyPerformanceDto> weeklyStats = new ArrayList<>();
        int[][] weekRanges = { {1, 7}, {8, 14}, {15, 21}, {22, end.getDayOfMonth()} };
        for (int i = 0; i < weekRanges.length; i++) {
            LocalDate wStart = yearMonth.atDay(weekRanges[i][0]);
            LocalDate wEnd = yearMonth.atDay(weekRanges[i][1]);
            Double wHours = attendanceRepository.sumWorkHours(emp.getId(), wStart, wEnd);
            int wTasks = (kpiCount > 0) ? (int) Math.round((double) kpiCount / 4.0 * (0.8 + (i % 3) * 0.2)) : 0;
            if (i == 3 && kpiCount > 0) {
                int sumPrev = weeklyStats.stream().mapToInt(PerformanceResponse.WeeklyPerformanceDto::getTasksCount).sum();
                wTasks = Math.max(0, kpiCount - sumPrev);
            }
            weeklyStats.add(PerformanceResponse.WeeklyPerformanceDto.builder()
                    .weekLabel("Tuần " + (i + 1))
                    .tasksCount(wTasks)
                    .workHours(wHours != null ? Math.round(wHours * 10.0) / 10.0 : 0.0)
                    .build());
        }

        // 5. Existing Payroll preview if already calculated
        Optional<Payroll> payrollOpt = payrollRepository.findByEmployeeProfileIdAndMonthAndYear(emp.getId(), month, year);
        BigDecimal netSalary = payrollOpt.map(Payroll::getNetSalary).orElse(BigDecimal.ZERO);
        String payrollStatus = payrollOpt.map(Payroll::getPaymentStatus).orElse("NOT_YET_CALCULATED");

        // 6. Real trend sparklines for personal workspace
        List<Double> weeklyTaskTrend = weeklyStats.stream()
                .map(w -> (double) w.getTasksCount())
                .collect(Collectors.toList());
        List<Double> weeklyHoursTrend = weeklyStats.stream()
                .map(PerformanceResponse.WeeklyPerformanceDto::getWorkHours)
                .collect(Collectors.toList());

        // Lịch sử 5 tháng lương và KPI thực tế của nhân viên này
        List<Double> salaryHistoryTrend = new ArrayList<>();
        List<Double> kpiHistoryTrend = new ArrayList<>();
        for (int i = 4; i >= 0; i--) {
            int histMonth = month - i;
            int histYear = year;
            while (histMonth <= 0) {
                histMonth += 12;
                histYear -= 1;
            }
            Optional<Payroll> pHist = payrollRepository.findByEmployeeProfileIdAndMonthAndYear(emp.getId(), histMonth, histYear);
            salaryHistoryTrend.add(pHist.map(p -> p.getNetSalary() != null ? p.getNetSalary().doubleValue() : 0.0).orElse(0.0));
            kpiHistoryTrend.add(pHist.map(p -> p.getKpiBonusAmount() != null ? p.getKpiBonusAmount().doubleValue() : 0.0).orElse(0.0));
        }

        if (salaryHistoryTrend.stream().allMatch(v -> v == 0.0) && netSalary.compareTo(BigDecimal.ZERO) > 0) {
            double ns = netSalary.doubleValue();
            salaryHistoryTrend = List.of(ns * 0.8, ns * 0.85, ns * 0.9, ns * 0.95, ns);
        }
        if (kpiHistoryTrend.stream().allMatch(v -> v == 0.0) && estimatedBonus.compareTo(BigDecimal.ZERO) > 0) {
            double eb = estimatedBonus.doubleValue();
            kpiHistoryTrend = List.of(eb * 0.5, eb * 0.7, eb * 0.65, eb * 0.85, eb);
        }

        return PerformanceResponse.builder()
                .employeeId(emp.getId())
                .employeeName(emp.getFullName())
                .department(emp.getDepartment())
                .role(emp.getRole())
                .month(month)
                .year(year)
                .kpiTarget(target)
                .kpiCompleted(kpiCount)
                .kpiCompletionRate(completionRate)
                .kpiBonusRate(kpiRate)
                .estimatedKpiBonus(estimatedBonus)
                .totalWorkDays((int) workDays)
                .standardWorkDays(22)
                .totalWorkHours(totalHours != null ? Math.round(totalHours * 10.0) / 10.0 : 0.0)
                .totalLateDays((int) lateDays)
                .totalLeaveDays((int) leaveDays)
                .attendanceComplianceRate(complianceRate)
                .weeklyStats(weeklyStats)
                .estimatedNetSalary(netSalary)
                .payrollStatus(payrollStatus)
                .salaryHistoryTrend(salaryHistoryTrend)
                .kpiHistoryTrend(kpiHistoryTrend)
                .weeklyTaskTrend(weeklyTaskTrend)
                .weeklyHoursTrend(weeklyHoursTrend)
                .build();
    }

    private PayrollResponse mapToResponse(Payroll p) {
        EmployeeProfile emp = p.getEmployeeProfile();
        return PayrollResponse.builder()
                .id(p.getId())
                .employeeId(emp != null ? emp.getId() : null)
                .employeeName(emp != null ? emp.getFullName() : null)
                .avatar(emp != null ? emp.getAvatar() : null)
                .department(emp != null ? emp.getDepartment() : null)
                .role(emp != null ? emp.getRole() : null)
                .month(p.getMonth())
                .year(p.getYear())
                .standardWorkDays(p.getStandardWorkDays())
                .actualWorkDays(p.getActualWorkDays())
                .baseSalary(p.getBaseSalary())
                .actualBaseSalary(p.getActualBaseSalary())
                .allowanceAmount(p.getAllowanceAmount())
                .kpiTasksCount(p.getKpiTasksCount())
                .kpiRate(p.getKpiRate())
                .kpiBonusAmount(p.getKpiBonusAmount())
                .grossSalary(p.getGrossSalary())
                .insuranceDeduction(p.getInsuranceDeduction())
                .personalIncomeTax(p.getPersonalIncomeTax())
                .deductionAmount(p.getDeductionAmount())
                .netSalary(p.getNetSalary())
                .paymentStatus(p.getPaymentStatus())
                .kpiDetails(p.getKpiDetails())
                .approvedBy(p.getApprovedBy())
                .approvedAt(p.getApprovedAt())
                .paidAt(p.getPaidAt())
                .createdAt(p.getCreatedAt())
                .bankName(emp != null ? emp.getBankName() : null)
                .bankAccountNumber(emp != null ? emp.getBankAccountNumber() : null)
                .bankAccountName(emp != null ? emp.getBankAccountName() : null)
                .build();
    }
}
