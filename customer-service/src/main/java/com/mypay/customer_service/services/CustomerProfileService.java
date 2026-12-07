package com.mypay.customer_service.services;


//import com.fasterxml.jackson.databind.ObjectMapper;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.customer_service.Exception.AppException;
import com.mypay.customer_service.Exception.ErrorCode;
import com.mypay.customer_service.dtos.message.NotificationMessage;
import com.mypay.customer_service.dtos.request.CustomerProfileRequest;
import com.mypay.customer_service.dtos.request.CustomerUpdateRequest;
import com.mypay.customer_service.dtos.response.CustomerDetailResponse;
import com.mypay.customer_service.dtos.response.CustomerResponse;
import com.mypay.customer_service.dtos.response.LinkedBankAccountResponse;
import com.mypay.customer_service.dtos.response.ProfileResponse;
import com.mypay.customer_service.entities.Customer;
import com.mypay.customer_service.entities.LinkedBankAccount;
import com.mypay.customer_service.entities.Wallet;
import com.mypay.customer_service.repositories.CustomerRepository;
import com.mypay.customer_service.repositories.KycProfileRepository;
import com.mypay.customer_service.repositories.LinkedBankAccountRepository;
import com.mypay.customer_service.repositories.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerProfileService {

    private final CustomerRepository customerRepository;
    private final WalletRepository walletRepository;
    private final KycProfileRepository kycProfileRepository;
    private final LinkedBankAccountRepository linkedBankAccountRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    private final Cloudinary cloudinary;
    private final KycService kycService;


    @Transactional
    public String onboardCustomer(String accountId, CustomerProfileRequest request) {
        if (customerRepository.findAllByAccountId(accountId).isPresent()) {
            throw new AppException(ErrorCode.CUSTOMER_PROFILE_EXISTED);
        }
        if (customerRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new AppException(ErrorCode.PHONE_ALREADY_EXISTS);
        }

        Customer newCustomer = Customer.builder()
                .accountId(accountId)
                .fullName(request.getFullName())
                .phoneNumber(request.getPhoneNumber())
                .dob(request.getDob())
                .gender(request.getGender())
                .address(request.getAddress())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        customerRepository.save(newCustomer);

        Wallet newWallet = Wallet.builder()
                .customer(newCustomer)
                .currency("VND")
                .tier("STANDARD")
                .status("ACTIVE")
                .build();

        walletRepository.save(newWallet);

        return "Khởi tạo hồ sơ và mở ví thành công!";
    }
    public CustomerResponse getCustomerByAccountId(String accId){
        String redisKey = "CUSTOMER:" + accId;
        try {
            String cached = redisTemplate.opsForValue().get(redisKey);
            if(cached != null){
                return objectMapper.readValue(cached, CustomerResponse.class);
            }
        } catch (Exception e) {
            log.warn("Lỗi Redis Customer, fallback về Database");
        }
        Customer customer = customerRepository.findAllByAccountId(accId).orElse(null);
        if (customer == null) {
            return null;
        }
        CustomerResponse response = new CustomerResponse();

        response.setCustomerId(customer.getId());
        response.setAccountId(customer.getAccountId());
        response.setAddress(customer.getAddress());
        response.setDob(customer.getDob());
        response.setAvatarUrl(customer.getAvatarUrl());
        response.setCreatedAt(customer.getCreatedAt());
        response.setUpdatedAt(customer.getUpdatedAt());
        response.setPhoneNumber(customer.getPhoneNumber());
        response.setFullName(customer.getFullName());
        response.setGender(customer.getGender());

        try {
            redisTemplate.opsForValue().set(redisKey, objectMapper.writeValueAsString(response), 5, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.error("Không thể lưu cache Customer");
        }
        return response;
    }

    public ProfileResponse getProfileByAccountId(String accId){
        String redisKey = "PROFILE:" + accId;
        try {
            String cachedProfile = redisTemplate.opsForValue().get(redisKey);
            if(cachedProfile != null){
                return objectMapper.readValue(cachedProfile,ProfileResponse.class);
            }
        }catch (Exception e){
            log.warn("Lỗi Redis, fallback về Database");
        }
        Customer customer = customerRepository.findAllByAccountId(accId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Wallet wallet = walletRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));


        ProfileResponse response = new ProfileResponse();

        response.setCustomerId(customer.getId());
        response.setAccountId(customer.getAccountId());
        response.setAddress(customer.getAddress());
        response.setDob(customer.getDob());
        response.setAvatarUrl(customer.getAvatarUrl());
        response.setCreatedAt(customer.getCreatedAt());
        response.setUpdatedAt(customer.getUpdatedAt());
        response.setPhoneNumber(customer.getPhoneNumber());
        response.setFullName(customer.getFullName());
        response.setGender(customer.getGender());

        response.setWalletId(wallet.getId());
        response.setWalletStatus(wallet.getStatus());
        response.setWalletCurrency(wallet.getCurrency());
        response.setWalletBalance(wallet.getBalance());
        response.setWalletTier(wallet.getTier());
        response.setWalletFrozenBalance(wallet.getFrozenBalance());


       kycProfileRepository.findByCustomerId(customer.getId()).ifPresent(kycProfile -> {
            response.setKycPrfId(kycProfile.getId());
            response.setStatusKycPrf(kycProfile.getStatus());
            response.setIdCardNumberKycPrf(kycProfile.getIdCardNumber());
            response.setFrontImageUrlKycPrf(kycProfile.getFrontImageUrl());
            response.setBackImageUrlKycPrf(kycProfile.getBackImageUrl());
            response.setRejectionReasonKycPrf(kycProfile.getRejectionReason());
            response.setVerifiedAtKycPrf(kycProfile.getVerifiedAt());
            response.setFaceVideoUrlKycPrf(kycProfile.getFaceVideoUrl());
        });
        List<LinkedBankAccount> linkedBanks = linkedBankAccountRepository.findAllByWalletId(wallet.getId());
        if (linkedBanks != null && !linkedBanks.isEmpty()) {
            List<LinkedBankAccountResponse> bankResponses = linkedBanks.stream().map(bank ->
                    LinkedBankAccountResponse.builder()
                            .linkBankAccountId(bank.getId())
                            .linkBankAccountBankCode(bank.getBankCode())
                            .linkBankAccountAccountNumber(bank.getAccountNumber())
                            .linkBankAccountAccountName(bank.getAccountName())
                            .linkBankAccountIsPrimary(bank.isPrimary())
                            .linkBankAccountLinkedAt(bank.getLinkedAt())
                            .build()
            ).toList();

            response.setLinkedBankAccounts(bankResponses);
        }
        try {
            String jsonStr = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(redisKey, jsonStr, 5, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.error("Không thể lưu cache");
        }
        return response;
    }
    @Transactional
    public String updateProfile(String accountId, CustomerUpdateRequest request) {
        Customer customer = customerRepository.findAllByAccountId(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND));

        if (request.getFullName() != null) customer.setFullName(request.getFullName());
        if (request.getPhoneNumber() != null) {
            if (!customer.getPhoneNumber().equals(request.getPhoneNumber()) && customerRepository.existsByPhoneNumber(request.getPhoneNumber())) {
                throw new AppException(ErrorCode.PHONE_ALREADY_EXISTS);
            }
            customer.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getDob() != null) customer.setDob(request.getDob());
        if (request.getGender() != null) customer.setGender(request.getGender());
        if (request.getAddress() != null) customer.setAddress(request.getAddress());
        if (request.getAvatarUrl() != null && !request.getAvatarUrl().isEmpty()) {
            String avatarUrl = kycService.uploadFileToCloudinary(request.getAvatarUrl(), "mypay/avatars");
            customer.setAvatarUrl(avatarUrl);
        }

        customer.setUpdatedAt(LocalDateTime.now());
        customerRepository.save(customer);
        redisTemplate.delete("PROFILE:" + accountId);
        redisTemplate.delete("CUSTOMER:" + accountId);
        NotificationMessage noti = NotificationMessage.builder()
                .accountId(accountId)
                .title("Cập nhật hồ sơ")
                .message("Thông tin cá nhân của bạn vừa được cập nhật thành công trên hệ thống.")
                .build();
        rabbitTemplate.convertAndSend("mypay_direct_exchange", "notification.req", noti);
        return "Cập nhật hồ sơ thành công!";
    }

    public List<CustomerDetailResponse> getAllCustomerDetails() {
        List<Customer> customers = customerRepository.findAll();
        List<CustomerDetailResponse> list = new java.util.ArrayList<>();

        for (Customer c : customers) {
            java.math.BigDecimal balance = java.math.BigDecimal.ZERO;
            String walletStatus = "NOT_CREATED";
            java.util.Optional<Wallet> walletOpt = walletRepository.findByCustomerId(c.getId());
            if (walletOpt.isPresent()) {
                balance = walletOpt.get().getBalance();
                walletStatus = walletOpt.get().getStatus();
            }

            String kycStatus = "UNVERIFIED";
            String idCard = null;
            java.util.Optional<com.mypay.customer_service.entities.KycProfile> kycOpt = kycProfileRepository.findByCustomerId(c.getId());
            if (kycOpt.isPresent()) {
                kycStatus = kycOpt.get().getStatus();
                idCard = kycOpt.get().getIdCardNumber();
            }

            list.add(CustomerDetailResponse.builder()
                    .customerId(c.getId())
                    .accountId(c.getAccountId())
                    .fullName(c.getFullName())
                    .phoneNumber(c.getPhoneNumber())
                    .address(c.getAddress())
                    .dob(c.getDob())
                    .gender(c.getGender())
                    .avatarUrl(c.getAvatarUrl())
                    .walletBalance(balance)
                    .walletStatus(walletStatus)
                    .kycStatus(kycStatus)
                    .idCardNumber(idCard)
                    .createdAt(c.getCreatedAt())
                    .build());
        }
        return list;
    }
}