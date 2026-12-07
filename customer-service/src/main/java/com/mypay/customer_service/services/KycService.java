package com.mypay.customer_service.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.customer_service.Exception.AppException;
import com.mypay.customer_service.Exception.ErrorCode;
import com.mypay.customer_service.dtos.message.NotificationMessage;
import com.mypay.customer_service.dtos.request.KycRequest;
import com.mypay.customer_service.dtos.response.KycProfileResponse;
import com.mypay.customer_service.entities.Customer;
import com.mypay.customer_service.entities.KycProfile;
import com.mypay.customer_service.repositories.CustomerRepository;
import com.mypay.customer_service.repositories.KycProfileRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class KycService {

    private final KycProfileRepository kycProfileRepository;
    private final CustomerRepository customerRepository;
    private final Cloudinary cloudinary;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;

    public String uploadFileToCloudinary(MultipartFile file, String folderName) {
        try {
            // Đẩy file lên thư mục chỉ định trên Cloudinary
            Map<String, Object> uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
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
    public String submitKyc(String accountId, KycRequest request) {
        Customer customer = customerRepository.findAllByAccountId(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND));
        KycProfile existingKyc = kycProfileRepository.findByCustomerId(customer.getId()).orElse(null);
        if (existingKyc != null) {
            if ("PENDING".equals(existingKyc.getStatus()) || "APPROVED".equals(existingKyc.getStatus())) {
                throw new AppException(ErrorCode.KYC_ALREADY_EXISTS);
            }
        }
        String frontUrl = uploadFileToCloudinary(request.getFrontImage(), "mypay/kyc");
        String backUrl = uploadFileToCloudinary(request.getBackImage(), "mypay/kyc");
        String videoUrl = null;

        if (request.getFaceVideo() != null && !request.getFaceVideo().isEmpty()) {
            videoUrl = uploadFileToCloudinary(request.getFaceVideo(), "mypay/kyc_videos");
        }
        if (existingKyc == null) {
            KycProfile kycProfile = KycProfile.builder()
                    .customer(customer)
                    .idCardNumber(request.getIdCardNumber())
                    .frontImageUrl(frontUrl)
                    .backImageUrl(backUrl)
                    .submitAt(LocalDateTime.now())
                    .faceVideoUrl(videoUrl)
                    .status("PENDING")
                    .build();
            kycProfileRepository.save(kycProfile);
        } else {
            existingKyc.setIdCardNumber(request.getIdCardNumber());
            existingKyc.setFrontImageUrl(frontUrl);
            existingKyc.setBackImageUrl(backUrl);
            existingKyc.setFaceVideoUrl(videoUrl);
            existingKyc.setSubmitAt(LocalDateTime.now());
            existingKyc.setStatus("PENDING"); // Đặt lại trạng thái chờ duyệt
            existingKyc.setRejectionReason(null); // Xóa lý do từ chối cũ
            existingKyc.setReviewedBy(null);
            existingKyc.setReviewerName(null);
            kycProfileRepository.save(existingKyc);
        }

        redisTemplate.delete("PROFILE:" + accountId);
        redisTemplate.delete("KYC:" + accountId);
        return "Nộp hồ sơ eKYC thành công, vui lòng chờ hệ thống phê duyệt!";
    }

    public KycProfileResponse getMyKycStatus(String accountId) {
        String redisKey = "KYC:" + accountId;
        try {
            String cached = redisTemplate.opsForValue().get(redisKey);
            if(cached != null){
                return objectMapper.readValue(cached, KycProfileResponse.class);
            }
        } catch (Exception e) {
            log.warn("Lỗi Redis KYC, fallback về DB");
        }
        Customer customer = customerRepository.findAllByAccountId(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND));

        KycProfile kycProfile = kycProfileRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new AppException(ErrorCode.KYC_NOT_FOUND));
        KycProfileResponse response = new KycProfileResponse();
        response.setId(kycProfile.getId());
        response.setStatus(kycProfile.getStatus());
        response.setIdCardNumber(kycProfile.getIdCardNumber());
        response.setFrontImageUrl(kycProfile.getFrontImageUrl());
        response.setBackImageUrl(kycProfile.getBackImageUrl());
        response.setRejectionReason(kycProfile.getRejectionReason());
        response.setVerifiedAt(kycProfile.getVerifiedAt());
        response.setSubmitAt(kycProfile.getSubmitAt());
        response.setFaceVideoUrl(kycProfile.getFaceVideoUrl());
        response.setReviewedBy(kycProfile.getReviewedBy());
        response.setReviewerName(kycProfile.getReviewerName());
        try {
            redisTemplate.opsForValue().set(redisKey, objectMapper.writeValueAsString(response), 10, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.error("Không thể lưu cache KycProfile");
        }
        return response;
    }

    @Transactional
    public String verifyKyc(String reviewerId,String reviewerName,String kycId, boolean isApproved, String rejectionReason) {
        KycProfile kyc = kycProfileRepository.findById(kycId)
                .orElseThrow(() -> new AppException(ErrorCode.KYC_NOT_FOUND));

        if (isApproved) {
            kyc.setStatus("APPROVED");
            kyc.setVerifiedAt(LocalDateTime.now());
            kyc.setReviewedBy(reviewerId);
            kyc.setReviewerName(reviewerName);
            kyc.setRejectionReason(null);
        } else {
            kyc.setStatus("REJECTED");
            kyc.setReviewedBy(reviewerId);
            kyc.setReviewerName(reviewerName);
            kyc.setRejectionReason(rejectionReason);
        }

        kycProfileRepository.save(kyc);
        String accountIdToClear = kyc.getCustomer().getAccountId();
        redisTemplate.delete("PROFILE:" + accountIdToClear);
        redisTemplate.delete("KYC:" + accountIdToClear);

        NotificationMessage noti = NotificationMessage.builder()
                .accountId(accountIdToClear)
                .title(isApproved ? "Xác thực eKYC thành công" : "eKYC bị từ chối")
                .message(isApproved ? "Chúc mừng! Hồ sơ định danh của bạn đã được duyệt. Trải nghiệm dịch vụ ngay."
                        : "Hồ sơ của bạn bị từ chối. Lý do: " + rejectionReason)
                .build();
        rabbitTemplate.convertAndSend("mypay_direct_exchange", "notification.req", noti);

        return isApproved ? "Đã duyệt hồ sơ eKYC thành công!" : "Đã từ chối hồ sơ eKYC.";
    }
    public Page<KycProfileResponse> getAllByPending(int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<KycProfile> kycProfiles = kycProfileRepository.findAllByStatus("PENDING",pageable);
        return kycProfiles.map(kycProfile -> KycProfileResponse.builder()
                .id(kycProfile.getId())
                .idCardNumber(kycProfile.getIdCardNumber())
                .rejectionReason(kycProfile.getRejectionReason())
                .status(kycProfile.getStatus())
                .verifiedAt(kycProfile.getVerifiedAt())
                .faceVideoUrl(kycProfile.getFaceVideoUrl())
                .frontImageUrl(kycProfile.getFrontImageUrl())
                .backImageUrl(kycProfile.getBackImageUrl())
                .submitAt(kycProfile.getSubmitAt())
                .reviewerName(kycProfile.getReviewerName())
                .reviewedBy(kycProfile.getReviewedBy())
                .build());
    }
}