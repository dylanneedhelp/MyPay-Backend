package com.mypay.loan_service.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.loan_service.Exception.AppException;
import com.mypay.loan_service.Exception.ErrorCode;
import com.mypay.loan_service.clients.CustomerServiceClient;
//import com.mypay.loan_service.clients.PaymentServiceClient;
import com.mypay.loan_service.configuration.RabbitMQConfig;
import com.mypay.loan_service.dtos.message.DisbursementSagaMessage;
import com.mypay.loan_service.dtos.message.NotificationMessage;
import com.mypay.loan_service.dtos.request.AppraisalRequest;
import com.mypay.loan_service.dtos.request.DecisionRequest;
import com.mypay.loan_service.dtos.LoanStatsDTO;
import com.mypay.loan_service.dtos.PerformanceStatsDTO;
import com.mypay.loan_service.dtos.response.*;
import com.mypay.loan_service.entities.*;
import com.mypay.loan_service.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminLoanService {

    private final LoanApplicationRepository applicationRepository;
    private final ValuationReportRepository valuationReportRepository;
    private final LoanRepository loanRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    //private final PaymentServiceClient paymentServiceClient;
    private final CustomerServiceClient customerServiceClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    private final InterestRateService interestRateService;
    private final SystemConfigHelper configHelper;

    @Transactional
    public String appraiseLoan(String applicationId, String appraiserId,String appraiserName, AppraisalRequest request) {
        LoanApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new AppException(ErrorCode.LOAN_APPLICATION_NOT_FOUND));

        if (!application.getStatus().equals("PENDING")) {
            throw new AppException(ErrorCode.INVALID_APPLICATION_STATUS);
        }
        BigDecimal appliedRate = interestRateService.calculateInterestRate(request.getApprovedAmount(), application.getTermMonths());
        
        // Tính toán / gán Điểm tín dụng (Credit Score 300 - 850)
        Integer score = request.getCreditScore();
        if (score == null || score < 300 || score > 850) {
            BigDecimal income = application.getMonthlyIncome() != null && application.getMonthlyIncome().compareTo(BigDecimal.ZERO) > 0 
                    ? application.getMonthlyIncome() : new BigDecimal("10000000");
            int months = application.getTermMonths() != null && application.getTermMonths() > 0 ? application.getTermMonths() : 12;
            BigDecimal monthlyPmt = request.getApprovedAmount().divide(BigDecimal.valueOf(months), 0, java.math.RoundingMode.HALF_UP);
            double dti = monthlyPmt.divide(income, 2, java.math.RoundingMode.HALF_UP).doubleValue();
            if (dti <= 0.20) score = 780;
            else if (dti <= 0.35) score = 710;
            else if (dti <= 0.50) score = 620;
            else score = 510;
        }

        ValuationReport report = ValuationReport.builder()
                .loanApplication(application)
                .appraiserId(appraiserId)
                .appraiserName(appraiserName)
                .valuationMethod(request.getValuationMethod())
                .estimatedValue(request.getEstimatedValue())
                .approvedAmount(request.getApprovedAmount())
                .appliedInterestRate(appliedRate)
                .creditScore(score)
                .notes(request.getNotes())
                .build();

        valuationReportRepository.save(report);

        application.setStatus("APPRAISING");
        application.setUpdatedAt(LocalDateTime.now());
        applicationRepository.save(application);
        redisTemplate.delete("LOAN_APPS:" + application.getAccountId());
        
        PerformanceStatsDTO perfStats = PerformanceStatsDTO.builder()
                .employeeId(appraiserId)
                .role("APPRAISER")
                .actionType("APPRAISED_LOAN")
                .referenceId(applicationId)
                .actionDate(LocalDateTime.now())
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "performance.stats.routing", perfStats);

        LoanStatsDTO loanStats = LoanStatsDTO.builder()
                .loanId(applicationId)
                .status("APPRAISING")
                .amount(request.getApprovedAmount().doubleValue())
                .customerId(application.getAccountId())
                .actorId(appraiserId)
                .lastModifiedDate(LocalDateTime.now())
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "loan.stats.routing", loanStats);

        return "Lưu báo cáo thẩm định thành công!";
    }

    @Transactional
    public String decideLoan(String approverId, String approverName,String applicationId, DecisionRequest request) {
        LoanApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new AppException(ErrorCode.LOAN_APPLICATION_NOT_FOUND));

        if (!application.getStatus().equals("APPRAISING")) {
            throw new AppException(ErrorCode.INVALID_APPLICATION_STATUS);
        }

        if (!request.getIsApproved()) {
            application.setStatus("REJECTED");
            application.setApprovedBy(approverId);
            application.setApproverName(approverName);
            application.setRejectionReason(request.getRejectionReason());
            application.setUpdatedAt(LocalDateTime.now());
            applicationRepository.save(application);
            NotificationMessage noti = NotificationMessage.builder()
                    .accountId(application.getAccountId())
                    .title("Hồ sơ vay bị từ chối")
                    .message("Hồ sơ vay " + formatCurrency(application.getRequestedAmount()) + " VND của bạn không được phê duyệt. Lý do: " + request.getRejectionReason())
                    .build();
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.NOTIFICATION_ROUTING_KEY, noti);
            
            PerformanceStatsDTO perfStats = PerformanceStatsDTO.builder()
                    .employeeId(approverId)
                    .role("APPROVER")
                    .actionType("REJECTED_LOAN")
                    .referenceId(applicationId)
                    .actionDate(LocalDateTime.now())
                    .build();
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "performance.stats.routing", perfStats);

            LoanStatsDTO loanStats = LoanStatsDTO.builder()
                    .loanId(applicationId)
                    .status("REJECTED")
                    .amount(application.getRequestedAmount().doubleValue())
                    .customerId(application.getAccountId())
                    .actorId(approverId)
                    .lastModifiedDate(LocalDateTime.now())
                    .build();
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "loan.stats.routing", loanStats);

            return "Đã từ chối hồ sơ vay.";
        }

        // --- NẾU ĐƯỢC DUYỆT ---
        ValuationReport report = valuationReportRepository.findByLoanApplicationId(applicationId);

        if(report == null){
            throw new AppException(ErrorCode.VALUATION_REPORT_NOT_FOUND);
        }

        // --- KIỂM TRA RÀNG BUỘC CẤU HÌNH ĐỘNG HỆ THỐNG ---
        Integer minScore = configHelper.getInteger("LOAN_CREDIT_SCORE_MIN", 450);
        Integer customerScore = report.getCreditScore();
        if (customerScore != null && customerScore < minScore) {
            log.warn("Hồ sơ {} có điểm tín dụng {} thấp hơn ngưỡng sàn cấu hình {}", applicationId, customerScore, minScore);
            throw new AppException(ErrorCode.CREDIT_SCORE_BELOW_MINIMUM);
        }

        // Xác định trần hạn mức theo phân hạng tín dụng
        BigDecimal tierLimit;
        String tierName;
        if (customerScore != null && customerScore >= 750) {
            tierLimit = configHelper.getBigDecimal("LOAN_MAX_TIER_1", new BigDecimal("100000000"));
            tierName = "Bạch Kim (≥ 750)";
        } else if (customerScore != null && customerScore >= 600) {
            tierLimit = configHelper.getBigDecimal("LOAN_MAX_TIER_2", new BigDecimal("50000000"));
            tierName = "Vàng (600 - 749)";
        } else {
            tierLimit = configHelper.getBigDecimal("LOAN_MAX_TIER_3", new BigDecimal("20000000"));
            tierName = "Bạc (450 - 599)";
        }

        if (report.getApprovedAmount() != null && report.getApprovedAmount().compareTo(tierLimit) > 0) {
            log.warn("Hạn mức đề xuất {} vượt quá trần hạn mức {} cho hạng {} của hồ sơ {}",
                    report.getApprovedAmount(), tierLimit, tierName, applicationId);
            throw new AppException(ErrorCode.LOAN_TIER_LIMIT_EXCEEDED);
        }

        application.setStatus("APPROVED");
        application.setApprovedBy(approverId);
        application.setApproverName(approverName);
        application.setUpdatedAt(LocalDateTime.now());
        applicationRepository.save(application);
        redisTemplate.delete("LOAN_APPS:" + application.getAccountId());
        NotificationMessage noti = NotificationMessage.builder()
                .accountId(application.getAccountId())
                .title("Hồ sơ vay được phê duyệt")
                .message("Chúc mừng! Hồ sơ vay của bạn đã được duyệt hạn mức " + formatCurrency(report.getApprovedAmount()) + " VND. Vui lòng vào ứng dụng để ký hợp đồng.")
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.NOTIFICATION_ROUTING_KEY, noti);
        
        PerformanceStatsDTO perfStats = PerformanceStatsDTO.builder()
                .employeeId(approverId)
                .role("APPROVER")
                .actionType("APPROVED_LOAN")
                .referenceId(applicationId)
                .actionDate(LocalDateTime.now())
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "performance.stats.routing", perfStats);

        LoanStatsDTO loanStats = LoanStatsDTO.builder()
                .loanId(applicationId)
                .status("APPROVED")
                .amount(report.getApprovedAmount().doubleValue())
                .customerId(application.getAccountId())
                .actorId(approverId)
                .lastModifiedDate(LocalDateTime.now())
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "loan.stats.routing", loanStats);

        return "Đã duyệt hồ sơ, khởi tạo khoản vay và lịch trả nợ thành công!";
    }



    // 3. Giải ngân: Gọi chéo sang Customer Service để nạp tiền vào ví
    @Transactional
    public String disburseLoan(String disburserId, String disburserName,String loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new AppException(ErrorCode.LOAN_NOT_FOUND));

        if (!loan.getStatus().equals("SIGNED")) throw new AppException(ErrorCode.LOAN_NOT_SIGNED);

        loan.setStatus("DISBURSING");
        loan.setDisbursedBy(disburserId);
        loan.setDisburserName(disburserName);
        loanRepository.save(loan);

        DisbursementSagaMessage message = DisbursementSagaMessage.builder()
                .loanId(loan.getId())
                .accountId(loan.getAccountId())
                .amount(loan.getPrincipalAmount())
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.PAYMENT_DISBURSE_ROUTING_KEY, message);

        return "Lệnh giải ngân đã được chuyển vào hàng đợi xử lý!";
    }
    @RabbitListener(queues = RabbitMQConfig.LOAN_DISBURSE_RESULT_QUEUE)
    @Transactional
    public void handleDisbursementResult(DisbursementSagaMessage resultMsg) {
        log.info("Nhận kết quả Giải ngân Saga từ Payment cho Khoản vay: {}", resultMsg.getLoanId());

        Loan loan = loanRepository.findById(resultMsg.getLoanId()).orElse(null);
        if (loan == null) return;

        if ("SUCCESS".equals(resultMsg.getPaymentStatus())) {
            loan.setStatus("ACTIVE");
            loan.setDisbursedAt(LocalDateTime.now());
            loanRepository.save(loan);
            log.info("Giải ngân thành công, Khoản vay {} đã kích hoạt tính lãi!", loan.getId());

            LoanApplication app = loan.getApplication();
            if (app != null) {
                app.setStatus("ACTIVE");
                app.setUpdatedAt(LocalDateTime.now());
                applicationRepository.save(app);
                try {
                    redisTemplate.delete("LOAN_APPS:" + loan.getAccountId());
                } catch (Exception ignored) {}
            }
            
            PerformanceStatsDTO perfStats = PerformanceStatsDTO.builder()
                    .employeeId(loan.getDisbursedBy())
                    .role("ACCOUNTANT")
                    .actionType("DISBURSED_LOAN")
                    .referenceId(loan.getId())
                    .actionDate(LocalDateTime.now())
                    .build();
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "performance.stats.routing", perfStats);

            LoanStatsDTO loanStats = LoanStatsDTO.builder()
                    .loanId(loan.getId())
                    .status("ACTIVE")
                    .amount(loan.getPrincipalAmount().doubleValue())
                    .customerId(loan.getAccountId())
                    .actorId(loan.getDisbursedBy())
                    .debtGroup(loan.getDebtGroup() != null ? loan.getDebtGroup() : 1)
                    .outstandingPrincipal(loan.getOutstandingPrincipal() != null ? loan.getOutstandingPrincipal().doubleValue() : loan.getPrincipalAmount().doubleValue())
                    .lastModifiedDate(LocalDateTime.now())
                    .build();
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "loan.stats.routing", loanStats);
        } else {
            // Lỗi (VD: Quỹ hết tiền) -> Rollback lại trạng thái SIGNED
            loan.setStatus("SIGNED");
            loanRepository.save(loan);
            log.error("Giải ngân thất bại: {}", resultMsg.getErrorMessage());
        }
    }
    public Page<LoanApplicationResponse> getLoanApplications(String status,int page,int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").ascending());
        Page<LoanApplication> loanApplications = applicationRepository.findAllByStatus(status,pageable);
        return loanApplications.map(loanApplication -> LoanApplicationResponse.builder()
                .id(loanApplication.getId())
                .accountName(getAccountName(loanApplication.getAccountId()))
                .purpose(loanApplication.getPurpose())
                .requestedAmount(loanApplication.getRequestedAmount())
                .rejectReason(loanApplication.getRejectionReason())
                .status(loanApplication.getStatus())
                .termMonths(loanApplication.getTermMonths())
                .createdAt(loanApplication.getCreatedAt())
                .updatedAt(loanApplication.getUpdatedAt())
                .monthlyIncome(loanApplication.getMonthlyIncome())
                .incomeProofUrl(loanApplication.getIncomeProofUrl())
                .occupation(loanApplication.getOccupation())
                .referenceName(loanApplication.getReferenceName())
                .referencePhone(loanApplication.getReferencePhone())
                .approverName(loanApplication.getApproverName())
                .interestMethod(loanApplication.getInterestMethod() != null ? loanApplication.getInterestMethod() : "REDUCING_BALANCE")
                .build());
    }
    public Page<LoanResponse> getLoansByStatus(String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return loanRepository.findByStatus(status, pageable)
                .map(loan -> LoanResponse.builder()
                        .loanId(loan.getId())
                        .principalAmount(loan.getPrincipalAmount())
                        .status(loan.getStatus())
                        .disbursedAt(loan.getDisbursedAt())
                        .debtGroup(loan.getDebtGroup())
                        .outstandingPrincipal(loan.getOutstandingPrincipal())
                        .interestRate(loan.getInterestRate())
                        .updatedAt(loan.getUpdatedAt())
                        .createdAt(loan.getCreatedAt())
                        .accountName(getAccountName(loan.getAccountId()))
                        .disburserName(loan.getDisburserName())
                        .interestMethod(loan.getInterestMethod() != null ? loan.getInterestMethod() : "REDUCING_BALANCE")
                        .build());
    }
    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "0";
        NumberFormat format = NumberFormat.getInstance(new Locale("vi", "VN"));
        return format.format(amount);
    }
    private String getAccountName(String accountId){
        ApiResponse<CustomerResponse> customerResponse = customerServiceClient.getCustomerByAccountId(accountId);
        if (customerResponse.getCode() != 1000 || customerResponse.getData() == null) {
            throw new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND);
        }
        return customerResponse.getData().getFullName();
    }
    public Page<ValuationReportResponse> getValuationReports(int page,int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<ValuationReport> reports = valuationReportRepository.findAll(pageable);
        if (reports == null) throw new AppException(ErrorCode.VALUATION_REPORT_NOT_FOUND);
        return reports.map(report -> ValuationReportResponse.builder()
                        .id(report.getId())
                        .valuationMethod(report.getValuationMethod())
                        .estimatedValue(report.getEstimatedValue())
                        .approvedAmount(report.getApprovedAmount())
                        .appliedInterestRate(report.getAppliedInterestRate())
                        .creditScore(report.getCreditScore())
                        .notes(report.getNotes())
                        .appraiserId(report.getAppraiserId())
                        .appraiserName(report.getAppraiserName())
                        .createdAt(report.getCreatedAt())
                        .build());
    }
    public ValuationReportResponse getValuationReportByapplicationId(String loanApplicationId) {
        var report = valuationReportRepository.findByLoanApplicationId(loanApplicationId);
        if (report == null) throw new AppException(ErrorCode.VALUATION_REPORT_NOT_FOUND);
        return ValuationReportResponse.builder()
                .id(report.getId())
                .valuationMethod(report.getValuationMethod())
                .estimatedValue(report.getEstimatedValue())
                .approvedAmount(report.getApprovedAmount())
                .appliedInterestRate(report.getAppliedInterestRate())
                .creditScore(report.getCreditScore())
                .notes(report.getNotes())
                .appraiserId(report.getAppraiserId())
                .appraiserName(report.getAppraiserName())
                .createdAt(report.getCreatedAt())
                .build();
    }

    public List<LoanResponse> getLoansByCustomer(String accountId) {
        return loanRepository.findAllByAccountId(accountId).stream()
                .map(loan -> LoanResponse.builder()
                        .loanId(loan.getId())
                        .principalAmount(loan.getPrincipalAmount())
                        .status(loan.getStatus())
                        .disbursedAt(loan.getDisbursedAt())
                        .debtGroup(loan.getDebtGroup())
                        .outstandingPrincipal(loan.getOutstandingPrincipal())
                        .interestRate(loan.getInterestRate())
                        .updatedAt(loan.getUpdatedAt())
                        .createdAt(loan.getCreatedAt())
                        .disburserName(loan.getDisburserName())
                        .interestMethod(loan.getInterestMethod() != null ? loan.getInterestMethod() : "REDUCING_BALANCE")
                        .build())
                .toList();
    }

    public com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse getEmployeeStats(String employeeId, String role, String period) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startCurrent;
        LocalDateTime endCurrent = now.plusMinutes(1);
        LocalDateTime startPrevious;
        LocalDateTime endPrevious;

        String p = (period != null && !period.trim().isEmpty()) ? period.toUpperCase() : "DAY";
        switch (p) {
            case "WEEK" -> {
                startCurrent = now.minusDays(7);
                startPrevious = now.minusDays(14);
                endPrevious = startCurrent;
            }
            case "MONTH" -> {
                startCurrent = now.minusDays(30);
                startPrevious = now.minusDays(60);
                endPrevious = startCurrent;
            }
            case "YEAR" -> {
                startCurrent = now.minusDays(365);
                startPrevious = now.minusDays(730);
                endPrevious = startCurrent;
            }
            default -> { // DAY
                p = "DAY";
                startCurrent = LocalDate.now().atStartOfDay();
                startPrevious = LocalDate.now().minusDays(1).atStartOfDay();
                endPrevious = startCurrent;
            }
        }

        long currentTasks = 0;
        long previousTasks = 0;
        long totalTasks = 0;
        long approvedCount = 0;
        long rejectedCount = 0;

        String r = (role != null) ? role.toUpperCase() : "";
        if ("APPRAISER".equals(r)) {
            currentTasks = valuationReportRepository.countByEmployeeAndPeriod(employeeId, startCurrent, endCurrent);
            previousTasks = valuationReportRepository.countByEmployeeAndPeriod(employeeId, startPrevious, endPrevious);
            totalTasks = valuationReportRepository.countByEmployeeTotal(employeeId);
        } else if ("APPROVER".equals(r)) {
            currentTasks = applicationRepository.countDecisionsByEmployeeAndPeriod(employeeId, startCurrent, endCurrent);
            previousTasks = applicationRepository.countDecisionsByEmployeeAndPeriod(employeeId, startPrevious, endPrevious);
            totalTasks = applicationRepository.countDecisionsByEmployeeTotal(employeeId);
            approvedCount = applicationRepository.countApprovedByEmployeeTotal(employeeId);
            rejectedCount = Math.max(0, totalTasks - approvedCount);
        } else if ("ACCOUNTANT".equals(r)) {
            currentTasks = loanRepository.countDisbursedByEmployeeAndPeriod(employeeId, startCurrent, endCurrent);
            previousTasks = loanRepository.countDisbursedByEmployeeAndPeriod(employeeId, startPrevious, endPrevious);
            totalTasks = loanRepository.countDisbursedByEmployeeTotal(employeeId);
        } else {
            // General query: check across all 3
            long vCur = valuationReportRepository.countByEmployeeAndPeriod(employeeId, startCurrent, endCurrent);
            long aCur = applicationRepository.countDecisionsByEmployeeAndPeriod(employeeId, startCurrent, endCurrent);
            long dCur = loanRepository.countDisbursedByEmployeeAndPeriod(employeeId, startCurrent, endCurrent);
            currentTasks = vCur + aCur + dCur;

            long vPrev = valuationReportRepository.countByEmployeeAndPeriod(employeeId, startPrevious, endPrevious);
            long aPrev = applicationRepository.countDecisionsByEmployeeAndPeriod(employeeId, startPrevious, endPrevious);
            long dPrev = loanRepository.countDisbursedByEmployeeAndPeriod(employeeId, startPrevious, endPrevious);
            previousTasks = vPrev + aPrev + dPrev;

            totalTasks = valuationReportRepository.countByEmployeeTotal(employeeId)
                    + applicationRepository.countDecisionsByEmployeeTotal(employeeId)
                    + loanRepository.countDisbursedByEmployeeTotal(employeeId);
        }

        long pendingApps = applicationRepository.countByStatus("PENDING");
        long pendingAppraising = applicationRepository.countByStatus("APPRAISING");
        long pendingDisburse = loanRepository.countByStatus("SIGNED");

        // 1. Phân bổ Điểm Tín Dụng (Credit Score Distribution) 100% từ Database
        long tier1 = valuationReportRepository.countByCreditScoreRange(300, 549);
        long tier2 = valuationReportRepository.countByCreditScoreRange(550, 649);
        long tier3 = valuationReportRepository.countByCreditScoreRange(650, 749);
        long tier4 = valuationReportRepository.countByCreditScoreRange(750, 850);
        java.util.List<com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.CreditScoreTierDto> creditScores = java.util.List.of(
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.CreditScoreTierDto.builder().tier("300-549 (Yếu)").count(tier1).color("#ef4444").desc("Rủi ro cao, cân nhắc từ chối").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.CreditScoreTierDto.builder().tier("550-649 (TB)").count(tier2).color("#f59e0b").desc("Rủi ro vừa, giảm hạn mức").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.CreditScoreTierDto.builder().tier("650-749 (Tốt)").count(tier3).color("#3b82f6").desc("Đạt chuẩn, duyệt hạn mức tốt").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.CreditScoreTierDto.builder().tier("750-850 (Cao)").count(tier4).color("#10b981").desc("Uy tín cao, ưu đãi lãi suất").build()
        );

        // 2. Cơ Cấu Quyết Định Phê Duyệt (Decision Stats) 100% từ Database
        long totalApprovedAll = applicationRepository.countByStatus("APPROVED");
        long totalRejectedAll = applicationRepository.countByStatus("REJECTED");
        java.util.List<com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.DecisionStatDto> decisionStats = java.util.List.of(
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.DecisionStatDto.builder().name("Đã Phê Duyệt").value(totalApprovedAll).color("#10b981").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.DecisionStatDto.builder().name("Đã Từ Chối").value(totalRejectedAll).color("#ef4444").build()
        );

        // 3. Phân Bổ Hạn Mức Tín Dụng (Loan Amount Tiers) 100% từ Database
        long tierUnder10M = applicationRepository.countByRequestedAmountLessThan(new BigDecimal("10000000"));
        long tier10to30M = applicationRepository.countByRequestedAmountBetween(new BigDecimal("10000000"), new BigDecimal("30000000"));
        long tier30to50M = applicationRepository.countByRequestedAmountBetween(new BigDecimal("30000000.01"), new BigDecimal("50000000"));
        long tierOver50M = applicationRepository.countByRequestedAmountGreaterThan(new BigDecimal("50000000"));
        java.util.List<com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.LoanTierDto> loanAmountTiers = java.util.List.of(
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.LoanTierDto.builder().tier("< 10 Triệu").count(tierUnder10M).color("#3b82f6").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.LoanTierDto.builder().tier("10M - 30M").count(tier10to30M).color("#6366f1").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.LoanTierDto.builder().tier("30M - 50M").count(tier30to50M).color("#8b5cf6").build(),
                com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.LoanTierDto.builder().tier("> 50 Triệu").count(tierOver50M).color("#ec4899").build()
        );

        return com.mypay.loan_service.dtos.response.EmployeeAuditStatsResponse.builder()
                .employeeId(employeeId)
                .period(p)
                .currentPeriodTasks(currentTasks)
                .previousPeriodTasks(previousTasks)
                .totalTasks(totalTasks)
                .approvedCount(approvedCount)
                .rejectedCount(rejectedCount)
                .pendingApplicationsCount(pendingApps)
                .pendingApprovalsCount(pendingAppraising)
                .pendingDisbursementsCount(pendingDisburse)
                .creditScoreDistribution(creditScores)
                .decisionStats(decisionStats)
                .loanAmountTiers(loanAmountTiers)
                .build();
    }

    public com.mypay.loan_service.dtos.response.EmployeeMonthlyKpiResponse getEmployeeMonthlyKpi(String employeeId, String role, int month, int year) {
        java.time.YearMonth yearMonth = java.time.YearMonth.of(year, month);
        LocalDateTime start = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime end = yearMonth.plusMonths(1).atDay(1).atStartOfDay();

        long count = 0;
        String r = (role != null) ? role.toUpperCase() : "";

        if ("APPRAISER".equals(r)) {
            count = valuationReportRepository.countByEmployeeAndPeriod(employeeId, start, end);
        } else if ("APPROVER".equals(r)) {
            count = applicationRepository.countDecisionsByEmployeeAndPeriod(employeeId, start, end);
        } else if ("ACCOUNTANT".equals(r)) {
            count = loanRepository.countDisbursedByEmployeeAndPeriod(employeeId, start, end);
        } else {
            long v = valuationReportRepository.countByEmployeeAndPeriod(employeeId, start, end);
            long a = applicationRepository.countDecisionsByEmployeeAndPeriod(employeeId, start, end);
            long d = loanRepository.countDisbursedByEmployeeAndPeriod(employeeId, start, end);
            count = v + a + d;
        }

        return com.mypay.loan_service.dtos.response.EmployeeMonthlyKpiResponse.builder()
                .employeeId(employeeId)
                .role(r)
                .month(month)
                .year(year)
                .completedTasksCount(count)
                .build();
    }
}