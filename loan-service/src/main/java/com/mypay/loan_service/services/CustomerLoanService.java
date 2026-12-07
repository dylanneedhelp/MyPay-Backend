package com.mypay.loan_service.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.loan_service.Exception.AppException;
import com.mypay.loan_service.Exception.ErrorCode;
//import com.mypay.loan_service.clients.PaymentServiceClient;
import com.mypay.loan_service.configuration.RabbitMQConfig;
import com.mypay.loan_service.dtos.message.NotificationMessage;
import com.mypay.loan_service.dtos.message.RepaymentSagaMessage;
import com.mypay.loan_service.dtos.request.DecisionRequest;
import com.mypay.loan_service.dtos.LoanStatsDTO;
import com.mypay.loan_service.dtos.response.*;
import com.mypay.loan_service.entities.Loan;
import com.mypay.loan_service.entities.LoanApplication;
import com.mypay.loan_service.entities.RepaymentSchedule;
import com.mypay.loan_service.entities.ValuationReport;
import com.mypay.loan_service.repositories.LoanApplicationRepository;
import com.mypay.loan_service.repositories.LoanRepository;
import com.mypay.loan_service.repositories.RepaymentScheduleRepository;
import com.mypay.loan_service.repositories.ValuationReportRepository;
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
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerLoanService {
    private final LoanRepository loanRepository;
    private final LoanApplicationRepository loanApplicationRepository;
   // private final PaymentServiceClient paymentServiceClient;
    private final RepaymentScheduleRepository scheduleRepository;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ValuationReportRepository valuationReportRepository;
    private final InterestRateService interestRateService;

    public List<LoanApplicationResponse> getMyApplications(String accountId){
        String redisKey = "LOAN_APPS:" + accountId;

        try {
            String cached = redisTemplate.opsForValue().get(redisKey);
            if (cached != null) {
                return objectMapper.readValue(cached, objectMapper.getTypeFactory().constructCollectionType(List.class, LoanApplicationResponse.class));
            }
        } catch (Exception e) {
            log.error("Không thể lưu cache LoanApplication");
        }
        List<LoanApplication> applications = loanApplicationRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        var responses = applications.stream().map(app -> {
            String status = app.getStatus();
            if ("SIGNED".equals(status)) {
                var loanOpt = loanRepository.findByApplicationId(app.getId());
                if (loanOpt.isPresent()) {
                    String loanStatus = loanOpt.get().getStatus();
                    if ("ACTIVE".equals(loanStatus) || "CLOSED".equals(loanStatus)) {
                        status = loanStatus;
                        app.setStatus(loanStatus);
                        app.setUpdatedAt(LocalDateTime.now());
                        loanApplicationRepository.save(app);
                    }
                }
            }
            return LoanApplicationResponse.builder()
                .id(app.getId())
                .accountName(app.getAccountId())
                .requestedAmount(app.getRequestedAmount())
                .termMonths(app.getTermMonths())
                .purpose(app.getPurpose())
                .rejectReason(app.getRejectionReason())
                .status(status)
                .createdAt(app.getCreatedAt())
                .updatedAt(app.getUpdatedAt())
                .interestMethod(app.getInterestMethod() != null ? app.getInterestMethod() : "REDUCING_BALANCE")
                .build();
        }).toList();
        try {
            redisTemplate.opsForValue().set(redisKey, objectMapper.writeValueAsString(responses), 5, TimeUnit.MINUTES);
        } catch (Exception e) {}

        return responses;
    }

    public Page<LoanResponse> getMyLoans(String accountId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return loanRepository.findByAccountId(accountId,pageable)
                .map(loan ->
                LoanResponse.builder()
                        .loanId(loan.getId())
                        .debtGroup(loan.getDebtGroup())
                        .status(loan.getStatus())
                        .interestRate(loan.getInterestRate())
                        .updatedAt(loan.getUpdatedAt())
                        .accountName(loan.getAccountId())
                        .outstandingPrincipal(loan.getOutstandingPrincipal())
                        .principalAmount(loan.getPrincipalAmount())
                        .disbursedAt(loan.getDisbursedAt())
                        .createdAt(loan.getCreatedAt())
                        .interestMethod(loan.getInterestMethod() != null ? loan.getInterestMethod() : "REDUCING_BALANCE")
                        .build()
                );

    }

    @Transactional
    public String acceptLoan(String applicationId, String accountId, DecisionRequest request) {
        LoanApplication application = loanApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new AppException(ErrorCode.LOAN_APPLICATION_NOT_FOUND));
        if (!application.getAccountId().equals(accountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        if (!application.getStatus().equals("APPROVED")) {
            throw new AppException(ErrorCode.LOAN_NOT_APPROVED);
        }

        // Lấy báo cáo thẩm định để biết số tiền được duyệt và lãi suất (hoặc bạn có thể lưu interestRate vào bảng LoanApplication trước đó)
        ValuationReport report = valuationReportRepository.findByLoanApplicationId(application.getId());
        if (report == null) {
            throw new AppException(ErrorCode.VALUATION_REPORT_NOT_FOUND);
        }
        application.setStatus("SIGNED");
        application.setUpdatedAt(LocalDateTime.now());
        loanApplicationRepository.save(application);

        String interestMethod = application.getInterestMethod() != null ? application.getInterestMethod() : "REDUCING_BALANCE";

        Loan loan = Loan.builder()
                .application(application)
                .accountId(application.getAccountId())
                .principalAmount(report.getApprovedAmount())
                .outstandingPrincipal(report.getApprovedAmount())
                .interestRate(report.getAppliedInterestRate())
                .interestMethod(interestMethod)
                .status("SIGNED")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        loanRepository.save(loan);
        generateRepaymentSchedule(loan, application.getTermMonths());
        redisTemplate.delete("LOAN_APPS:" + accountId);
        NotificationMessage noti = NotificationMessage.builder()
                .accountId(application.getAccountId())
                .title("Bạn đã ký thành công hợp đồng vay")
                .message("Xác nhận hợp đồng vay #"+application.getId()+" thành công! Vui lòng chờ hệ thống kế toán giải ngân.")
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.NOTIFICATION_ROUTING_KEY, noti);
        return "Xác nhận hợp đồng vay thành công! Vui lòng chờ hệ thống kế toán giải ngân.";
    }

    private void generateRepaymentSchedule(Loan loan, int termMonths) {
        BigDecimal principalPerMonth = loan.getPrincipalAmount().divide(new BigDecimal(termMonths), 0, RoundingMode.HALF_UP);
        BigDecimal currentOutstanding = loan.getPrincipalAmount();
        BigDecimal monthlyInterestRate = loan.getInterestRate().divide(new BigDecimal(1200), 6, RoundingMode.HALF_UP); // Lãi năm chia 12, chia 100
        String method = loan.getInterestMethod() != null ? loan.getInterestMethod() : "REDUCING_BALANCE";

        List<RepaymentSchedule> schedules = new ArrayList<>();
        LocalDate nextDueDate = LocalDate.now().plusMonths(1);

        // Đối với FLAT_RATE: Lãi tính đều trên số tiền vay ban đầu
        BigDecimal fixedInterest = "FLAT_RATE".equalsIgnoreCase(method)
                ? loan.getPrincipalAmount().multiply(monthlyInterestRate).setScale(0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        for (int i = 1; i <= termMonths; i++) {
            BigDecimal interestDue = "FLAT_RATE".equalsIgnoreCase(method)
                    ? fixedInterest
                    : currentOutstanding.multiply(monthlyInterestRate).setScale(0, RoundingMode.HALF_UP);

            // Kỳ cuối cùng phải gánh số dư lẻ (nếu có do chia làm tròn)
            BigDecimal principalDue = (i == termMonths) ? currentOutstanding : principalPerMonth;

            RepaymentSchedule schedule = RepaymentSchedule.builder()
                    .loan(loan)
                    .installmentNumber(i)
                    .dueDate(nextDueDate)
                    .principalDue(principalDue)
                    .interestDue(interestDue)
                    .status("UNPAID")
                    .build();
            schedules.add(schedule);

            currentOutstanding = currentOutstanding.subtract(principalDue);
            nextDueDate = nextDueDate.plusMonths(1);
        }
        scheduleRepository.saveAll(schedules);
    }

    public LoanSimulationResponse simulateLoanSchedule(com.mypay.loan_service.dtos.request.LoanSimulationRequest request) {
        BigDecimal principal = request.getPrincipalAmount();
        int termMonths = request.getTermMonths();
        String method = "FLAT_RATE".equalsIgnoreCase(request.getInterestMethod()) ? "FLAT_RATE" : "REDUCING_BALANCE";

        // Lấy lãi suất theo khung số tiền và kỳ hạn từ InterestRateService
        BigDecimal annualRate = interestRateService.calculateInterestRate(principal, termMonths);
        BigDecimal monthlyRate = annualRate.divide(new BigDecimal(1200), 6, RoundingMode.HALF_UP);

        BigDecimal principalPerMonth = principal.divide(new BigDecimal(termMonths), 0, RoundingMode.HALF_UP);
        BigDecimal currentOutstanding = principal;
        BigDecimal totalInterest = BigDecimal.ZERO;

        List<LoanSimulationResponse.SimulationInstallmentDto> scheduleList = new ArrayList<>();
        LocalDate nextDueDate = LocalDate.now().plusMonths(1);

        BigDecimal firstMonthPayment = BigDecimal.ZERO;
        BigDecimal fixedMonthlyPayment = BigDecimal.ZERO;

        if ("FLAT_RATE".equals(method)) {
            BigDecimal fixedInterest = principal.multiply(monthlyRate).setScale(0, RoundingMode.HALF_UP);
            fixedMonthlyPayment = principalPerMonth.add(fixedInterest);

            for (int i = 1; i <= termMonths; i++) {
                BigDecimal principalDue = (i == termMonths) ? currentOutstanding : principalPerMonth;
                BigDecimal interestDue = fixedInterest;
                totalInterest = totalInterest.add(interestDue);

                currentOutstanding = currentOutstanding.subtract(principalDue);

                scheduleList.add(LoanSimulationResponse.SimulationInstallmentDto.builder()
                        .installmentNumber(i)
                        .dueDate(nextDueDate.toString())
                        .principalDue(principalDue)
                        .interestDue(interestDue)
                        .totalDue(principalDue.add(interestDue))
                        .remainingPrincipal(currentOutstanding.max(BigDecimal.ZERO))
                        .build());

                nextDueDate = nextDueDate.plusMonths(1);
            }
            firstMonthPayment = fixedMonthlyPayment;
        } else {
            // REDUCING_BALANCE: Dư nợ giảm dần
            for (int i = 1; i <= termMonths; i++) {
                BigDecimal interestDue = currentOutstanding.multiply(monthlyRate).setScale(0, RoundingMode.HALF_UP);
                BigDecimal principalDue = (i == termMonths) ? currentOutstanding : principalPerMonth;
                totalInterest = totalInterest.add(interestDue);

                BigDecimal totalDue = principalDue.add(interestDue);
                if (i == 1) {
                    firstMonthPayment = totalDue;
                }

                currentOutstanding = currentOutstanding.subtract(principalDue);

                scheduleList.add(LoanSimulationResponse.SimulationInstallmentDto.builder()
                        .installmentNumber(i)
                        .dueDate(nextDueDate.toString())
                        .principalDue(principalDue)
                        .interestDue(interestDue)
                        .totalDue(totalDue)
                        .remainingPrincipal(currentOutstanding.max(BigDecimal.ZERO))
                        .build());

                nextDueDate = nextDueDate.plusMonths(1);
            }
            fixedMonthlyPayment = null; // Trả giảm dần theo từng tháng
        }

        return LoanSimulationResponse.builder()
                .principalAmount(principal)
                .termMonths(termMonths)
                .interestRate(annualRate)
                .interestMethod(method)
                .monthlyPaymentFirstMonth(firstMonthPayment)
                .monthlyPaymentFixed(fixedMonthlyPayment)
                .totalInterest(totalInterest)
                .totalRepayment(principal.add(totalInterest))
                .schedule(scheduleList)
                .build();
    }
    @Transactional
    public String rejectLoan(String applicationId, String accountId) {
        LoanApplication application = loanApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new AppException(ErrorCode.LOAN_APPLICATION_NOT_FOUND));

        if (!application.getAccountId().equals(accountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        if (!application.getStatus().equals("APPROVED")) {
            throw new AppException(ErrorCode.INVALID_APPLICATION_STATUS);
        }
        application.setStatus("CANCELLED");
        application.setUpdatedAt(LocalDateTime.now());
        loanApplicationRepository.save(application);

        // 4. Xóa Cache để App React Native load lại danh sách thấy chữ CANCELLED ngay
        redisTemplate.delete("LOAN_APPS:" + accountId);
        NotificationMessage noti = NotificationMessage.builder()
                .accountId(application.getAccountId())
                .title("Bạn đã hủy hợp đồng vay")
                .message("Bạn đã từ chối hợp đồng vay #"+application.getId()+" này. Hồ sơ đã bị hủy!")
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.NOTIFICATION_ROUTING_KEY, noti);
        return "Bạn đã từ chối hợp đồng vay này. Hồ sơ đã bị hủy!";
    }
    @Transactional
    public RepaymentResponse repayInstallment(String accountId, String scheduleId) {
        // 1. Tìm kỳ trả nợ (Schedule)
        RepaymentSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new AppException(ErrorCode.SCHEDULE_NOT_FOUND));

        Loan loan = schedule.getLoan();

        if (!loan.getAccountId().equals(accountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        if (schedule.getStatus().equals("PAID")) {
            throw new AppException(ErrorCode.SCHEDULE_ALREADY_PAID);
        }

        BigDecimal totalAmountDue = schedule.getPrincipalDue()
                .add(schedule.getInterestDue())
                .add(schedule.getPenaltyFee());
        schedule.setStatus("PROCESSING");
        scheduleRepository.save(schedule);
        BigDecimal penaltyFee = schedule.getPenaltyFee() != null ? schedule.getPenaltyFee() : BigDecimal.ZERO;
        RepaymentSagaMessage message = RepaymentSagaMessage.builder()
                .scheduleId(scheduleId)
                .loanId(loan.getId())
                .amount(totalAmountDue)
                .principalAmount(schedule.getPrincipalDue())
                .interestAmount(schedule.getInterestDue())
                .penaltyAmount(penaltyFee)
                .accountId(accountId)
                .build();
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME,RabbitMQConfig.PAYMENT_REPAY_ROUTING_KEY,message);
        return RepaymentResponse.builder()
                .transactionId("ĐANG XỬ LÝ")
                .amount(totalAmountDue)
                .message("Yêu cầu thanh toán đang được xử lý bất đồng bộ!")
                .destinationName("Khoản vay #" + loan.getId().substring(0, 8))
                .build();
    }


    @RabbitListener(queues = RabbitMQConfig.LOAN_REPAY_RESULT_QUEUE)
    @Transactional
    public void handleRepaymentResult(RepaymentSagaMessage resultMsg){
        log.info("Nhận kết quả Saga từ Payment cho Schedule ID: {}", resultMsg.getScheduleId());
        RepaymentSchedule schedule = scheduleRepository.findById(resultMsg.getScheduleId()).orElse(null);
        if(schedule == null) return;
        Loan loan = schedule.getLoan();
        if("SUCCESS".equals(resultMsg.getPaymentStatus())){
            int rowAffected = scheduleRepository.markAsPaidSafely(schedule.getId());
            if(rowAffected>0){
                loan.setOutstandingPrincipal(loan.getOutstandingPrincipal().subtract(schedule.getPrincipalDue()));
                if(loan.getOutstandingPrincipal().compareTo(BigDecimal.ZERO)<=0){
                    loan.setOutstandingPrincipal(BigDecimal.ZERO);
                    loan.setStatus("CLOSED");

                    LoanApplication app = loan.getApplication();
                    if (app != null) {
                        app.setStatus("CLOSED");
                        app.setUpdatedAt(LocalDateTime.now());
                        loanApplicationRepository.save(app);
                    }
                    try {
                        redisTemplate.delete("LOAN_APPS:" + loan.getAccountId());
                    } catch (Exception ignored) {}
                    
                    LoanStatsDTO loanStats = LoanStatsDTO.builder()
                            .loanId(loan.getId())
                            .status("CLOSED")
                            .amount(loan.getPrincipalAmount().doubleValue())
                            .customerId(loan.getAccountId())
                            .actorId("SYSTEM")
                            .debtGroup(loan.getDebtGroup() != null ? loan.getDebtGroup() : 1)
                            .outstandingPrincipal(0.0)
                            .lastModifiedDate(LocalDateTime.now())
                            .build();
                    rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, "loan.stats.routing", loanStats);
                }
                loanRepository.save(loan);
                NotificationMessage noti = NotificationMessage.builder()
                        .accountId(loan.getAccountId())
                        .title("THANH TOÁN KÌ HẠN "+schedule.getInstallmentNumber() +" THÀNH CÔNG")
                        .message("Bạn đã thanh toán thành công với số tiền "+formatCurrency(resultMsg.getAmount())+" VND cho khoản vay "+resultMsg.getLoanId()+" kỳ này. Chốt nợ thành công!")
                        .build();
                rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.NOTIFICATION_ROUTING_KEY, noti);
                log.info("Giao dịch bù trừ SAGA: Chốt nợ thành công!");
            }
        }else{
            schedule.setStatus("UNPAID"); // Rollback
            scheduleRepository.save(schedule);
            NotificationMessage noti = NotificationMessage.builder()
                    .accountId(loan.getAccountId())
                    .title("THANH TOÁN KÌ HẠN "+ schedule.getInstallmentNumber() +" THẤT BẠI")
                    .message("Bạn đã thanh toán không thành công với số tiền "+formatCurrency(resultMsg.getAmount())+" VND cho khoản vay "+resultMsg.getLoanId()+" kỳ này. Trả nợ thất bại!")
                    .build();
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.NOTIFICATION_ROUTING_KEY, noti);
            log.error("Giao dịch bù trừ SAGA: Trả nợ thất bại do - {}", resultMsg.getErrorMessage());
        }
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "0";
        NumberFormat format = NumberFormat.getInstance(new Locale("vi", "VN"));
        return format.format(amount);
    }
    public Page<RepaymentScheduleResponse> getSchedulesByLoan(String loanId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("dueDate").ascending());
        Page<RepaymentSchedule> repaymentSchedules =  scheduleRepository.findByLoanId(loanId, pageable);
        return repaymentSchedules.map(repaymentSchedule -> RepaymentScheduleResponse.builder()
                .repaymentScheduleResponseId(repaymentSchedule.getId())
                .installmentNumber(repaymentSchedule.getInstallmentNumber())
                .dueDate(repaymentSchedule.getDueDate())
                .principalDue(repaymentSchedule.getPrincipalDue())
                .interestDue(repaymentSchedule.getInterestDue())
                .penaltyFee(repaymentSchedule.getPenaltyFee())
                .status(repaymentSchedule.getStatus())
                .paidAt(repaymentSchedule.getPaidAt())
                .build());
    }
    public String checkScheduleStatus(String scheduleId) {
        RepaymentSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new AppException(ErrorCode.SCHEDULE_NOT_FOUND));
        return schedule.getStatus(); // Sẽ trả về PROCESSING, PAID, hoặc UNPAID
    }

}
