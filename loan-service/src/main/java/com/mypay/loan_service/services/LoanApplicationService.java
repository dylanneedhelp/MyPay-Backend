package com.mypay.loan_service.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.loan_service.Exception.AppException;
import com.mypay.loan_service.Exception.ErrorCode;
import com.mypay.loan_service.clients.CustomerServiceClient;
import com.mypay.loan_service.dtos.request.LoanApplyRequest;
import com.mypay.loan_service.dtos.response.ApiResponse;
import com.mypay.loan_service.dtos.response.KycProfileResponse;
import com.mypay.loan_service.dtos.response.LoanApplicationResponse;
import com.mypay.loan_service.entities.LoanApplication;
import com.mypay.loan_service.repositories.LoanApplicationRepository;
import com.mypay.loan_service.repositories.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanApplicationService {

    private final LoanApplicationRepository loanApplicationRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Cloudinary cloudinary;
    private final CustomerServiceClient customerServiceClient;
    private final LoanRepository loanRepository;

    private String uploadFileToCloudinary(MultipartFile file, String folderName) {
        try {
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", folderName,
                    "resource_type", "auto"
            ));
            return uploadResult.get("secure_url").toString();
        } catch (IOException e) {
            log.error("Lỗi upload file lên Cloudinary: {}", e.getMessage());
            throw new RuntimeException("Không thể tải tệp lên máy chủ lưu trữ!"); // Hoặc tạo 1 ErrorCode riêng cho lỗi upload
        }
    }
    @Transactional
    public String applyForLoan(String accountId, LoanApplyRequest request) {

        ApiResponse<KycProfileResponse> kycResponse = customerServiceClient.getKycByAccountId(accountId);
        if (kycResponse.getCode() != 1000 || kycResponse.getData() == null) {
            throw new AppException(ErrorCode.KYC_NOT_FOUND);
        }

        String kycStatus = kycResponse.getData().getStatus();
        if (!"APPROVED".equals(kycStatus)) {
            throw new AppException(ErrorCode.KYC_NOT_APPROVED);
        }

        // 2. KIỂM TRA ĐIỀU KIỆN 2: CÓ KHOẢN VAY NÀO ĐANG TỒN TẠI KHÔNG?
        // Chỉ cho phép vay tiếp nếu các hồ sơ cũ không ở trạng thái đang xử lý (PENDING, APPRAISING, APPROVED)
        // và không có khoản nợ nào chưa hoàn tất (SIGNED, DISBURSING, ACTIVE)
        List<String> activeAppStatuses = List.of("PENDING", "APPRAISING", "APPROVED");
        boolean hasActiveLoan = loanApplicationRepository.existsByAccountIdAndStatusIn(accountId, activeAppStatuses);
        List<String> activeLoanStatuses = List.of("SIGNED", "DISBURSING", "ACTIVE");
        boolean hasUnpaidDebt = loanRepository.existsByAccountIdAndStatusIn(accountId, activeLoanStatuses);
        if (hasActiveLoan || hasUnpaidDebt) {
            throw new AppException(ErrorCode.LOAN_LIMIT_EXCEEDED);
        }

        List<Integer> allowedTerms = List.of(3, 6, 9, 12, 18, 24, 36, 48, 60);
        if (!allowedTerms.contains(request.getTermMonths())) {
            throw new AppException(ErrorCode.INVALID_LOAN_TERM);
        }

        if (request.getRequestedAmount().compareTo(new BigDecimal("10000000")) < 0 && request.getTermMonths() > 12) {
            throw new AppException(ErrorCode.LOAN_TERM_TOO_LONG_FOR_AMOUNT);
        }
        String uploadedUrl = "";
        if (request.getIncomeProofFile() != null && !request.getIncomeProofFile().isEmpty()) {
            uploadedUrl = uploadFileToCloudinary(request.getIncomeProofFile(), "mypay/application");
        }
        String method = "FLAT_RATE".equalsIgnoreCase(request.getInterestMethod()) ? "FLAT_RATE" : "REDUCING_BALANCE";
        LoanApplication application = LoanApplication.builder()
                .accountId(accountId)
                .requestedAmount(request.getRequestedAmount())
                .termMonths(request.getTermMonths())
                .purpose(request.getPurpose())
                .monthlyIncome(request.getMonthlyIncome())
                .occupation(request.getOccupation())
                .referenceName(request.getReferenceName())
                .referencePhone(request.getReferencePhone())
                .incomeProofUrl(uploadedUrl)
                .interestMethod(method)
                .status("PENDING")
                .updatedAt(LocalDateTime.now())
                .build();

        loanApplicationRepository.save(application);
        redisTemplate.delete("LOAN_APPS:" + accountId);
        return "Nộp hồ sơ vay vốn thành công! Hệ thống đang tiến hành thẩm định.";
    }

    public List<LoanApplicationResponse> getMyApplications(String accountId) {
        List<LoanApplication> loanApplications= loanApplicationRepository.findAllByAccountId(accountId);
        if(loanApplications == null){
            throw new AppException(ErrorCode.LOAN_APPLICATION_NOT_FOUND);
        }
        List<LoanApplicationResponse> responses = new ArrayList<>();
        for(LoanApplication loan : loanApplications){
            String status = loan.getStatus();
            if ("SIGNED".equals(status)) {
                var loanOpt = loanRepository.findByApplicationId(loan.getId());
                if (loanOpt.isPresent()) {
                    String loanStatus = loanOpt.get().getStatus();
                    if ("ACTIVE".equals(loanStatus) || "CLOSED".equals(loanStatus)) {
                        status = loanStatus;
                        loan.setStatus(loanStatus);
                        loan.setUpdatedAt(LocalDateTime.now());
                        loanApplicationRepository.save(loan);
                    }
                }
            }
            LoanApplicationResponse dto = LoanApplicationResponse.builder()
                    .id(loan.getId())
                    .accountName(loan.getAccountId())
                    .createdAt(loan.getCreatedAt())
                    .status(status)
                    .updatedAt(loan.getUpdatedAt())
                    .termMonths(loan.getTermMonths())
                    .purpose(loan.getPurpose())
                    .requestedAmount(loan.getRequestedAmount())
                    .monthlyIncome(loan.getMonthlyIncome())
                    .referenceName(loan.getReferenceName())
                    .referencePhone(loan.getReferencePhone())
                    .rejectReason(loan.getRejectionReason())
                    .incomeProofUrl(loan.getIncomeProofUrl())
                    .occupation(loan.getOccupation())
                    .approverName(loan.getApproverName())
                    .interestMethod(loan.getInterestMethod() != null ? loan.getInterestMethod() : "REDUCING_BALANCE")
                    .build();
            responses.add(dto);
        }
        return responses;
    }
}