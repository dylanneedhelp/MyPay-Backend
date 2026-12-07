package com.mypay.customer_service.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.customer_service.Exception.AppException;
import com.mypay.customer_service.Exception.ErrorCode;
import com.mypay.customer_service.dtos.request.BankLinkRequest;
import com.mypay.customer_service.dtos.response.InternalWalletResponse;
import com.mypay.customer_service.dtos.response.LinkedBankAccountResponse;
import com.mypay.customer_service.dtos.response.WalletResponse;
import com.mypay.customer_service.entities.Customer;
import com.mypay.customer_service.entities.KycProfile;
import com.mypay.customer_service.entities.LinkedBankAccount;
import com.mypay.customer_service.entities.Wallet;
import com.mypay.customer_service.repositories.CustomerRepository;
import com.mypay.customer_service.repositories.KycProfileRepository;
import com.mypay.customer_service.repositories.LinkedBankAccountRepository;
import com.mypay.customer_service.repositories.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final CustomerRepository customerRepository;
    private final LinkedBankAccountRepository linkedBankAccountRepository;
    private final KycProfileRepository kycProfileRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final SystemConfigHelper configHelper;

    public WalletResponse getWalletInfo2(String accountId) {
        Customer customer = customerRepository.findAllByAccountId(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND));

        Wallet wallet= walletRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        WalletResponse response = new WalletResponse();
        response.setId(wallet.getId());
        response.setStatus(wallet.getStatus());
        response.setCurrency(wallet.getCurrency());
        response.setBalance(wallet.getBalance());
        response.setTier(wallet.getTier());
        response.setFrozenBalance(wallet.getFrozenBalance());
        return response;
    }
    public Wallet getWalletInfo(String accountId) {
        Customer customer = customerRepository.findAllByAccountId(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND));

        return walletRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));

    }
    @Transactional
    public String updateWalletStatus(String accountId, String status) {
        Wallet wallet = getWalletInfo(accountId);

        if (wallet.getStatus().equals(status)) {
            throw new AppException(ErrorCode.WALLET_ALREADY_BLOCKED);
        }

        wallet.setStatus(status);
        walletRepository.save(wallet);
        redisTemplate.delete("PROFILE:" + accountId);
        return "Cập nhật trạng thái ví thành công: " + status;
    }
    public List<LinkedBankAccountResponse> getLinkedBanks(String accountId) {
        String redisKey = "BANKS:" + accountId;
        try {
            String cached = redisTemplate.opsForValue().get(redisKey);
            if (cached != null) {
                return objectMapper.readValue(cached, objectMapper.getTypeFactory().constructCollectionType(List.class, LinkedBankAccountResponse.class));
            }
        } catch (Exception e) {
            log.warn("Lỗi Redis Banks, fallback về DB");
        }
        Wallet wallet = getWalletInfo(accountId);
        List<LinkedBankAccount> linkedBankAccounts = linkedBankAccountRepository.findAllByWalletId(wallet.getId());
        List<LinkedBankAccountResponse> responses = new ArrayList<LinkedBankAccountResponse>();
        if (linkedBankAccounts != null) {
            for (LinkedBankAccount bank : linkedBankAccounts) {
                LinkedBankAccountResponse dto = LinkedBankAccountResponse.builder()
                        .linkBankAccountId(bank.getId())
                        .linkBankAccountBankCode(bank.getBankCode())
                        .linkBankAccountAccountNumber(bank.getAccountNumber())
                        .linkBankAccountAccountName(bank.getAccountName())
                        .linkBankAccountIsPrimary(bank.isPrimary())
                        .linkBankAccountLinkedAt(bank.getLinkedAt())
                        .build();
                responses.add(dto);
            }
        }
        try {
            redisTemplate.opsForValue().set(redisKey, objectMapper.writeValueAsString(responses), 30, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.error("Không thể lưu cache LinkedBankAccount");
        }
        return responses;
    }
    public Boolean checkKyc(String accountId){
        Customer customer = customerRepository.findByAccountId(accountId);
        KycProfile kyc = kycProfileRepository.findByCustomerId(customer.getId()).orElse(null);
        if (kyc == null || !kyc.getStatus().equals("APPROVED")) {
            return false;
        }
        return true;
    }
    @Transactional
    public String linkBankAccount(String accountId, BankLinkRequest request) {

        Wallet wallet = getWalletInfo(accountId);
        KycProfile kyc = kycProfileRepository.findByCustomerId(wallet.getCustomer().getId()).orElse(null);
        if (kyc == null || !kyc.getStatus().equals("APPROVED")) {
            throw new AppException(ErrorCode.KYC_REQUIRED);
        }
        if (linkedBankAccountRepository.existsByWalletIdAndAccountNumber(wallet.getId(), request.getAccountNumber())) {
            throw new AppException(ErrorCode.BANK_ACCOUNT_ALREADY_EXISTS);
        }

        boolean hasPrimary = linkedBankAccountRepository.findByWalletIdAndIsPrimaryTrue(wallet.getId()).isPresent();

        LinkedBankAccount bankAccount = LinkedBankAccount.builder()
                .wallet(wallet)
                .bankCode(request.getBankCode().toUpperCase())
                .accountNumber(request.getAccountNumber())
                .accountName(request.getAccountName())
                .isPrimary(!hasPrimary)
                .linkedAt(LocalDateTime.now())
                .build();

        linkedBankAccountRepository.save(bankAccount);
        redisTemplate.delete("PROFILE:" + accountId);
        redisTemplate.delete("BANKS:" + accountId);
        return "Liên kết tài khoản ngân hàng thành công!";
    }
    @Transactional
    public String setPrimaryBank(String accountId, String bankId) {
        Wallet wallet = getWalletInfo(accountId);

        LinkedBankAccount targetBank = linkedBankAccountRepository.findByIdAndWalletId(bankId, wallet.getId())
                .orElseThrow(() -> new AppException(ErrorCode.BANK_ACCOUNT_NOT_FOUND));


        linkedBankAccountRepository.findByWalletIdAndIsPrimaryTrue(wallet.getId()).ifPresent(oldPrimary -> {
            if(targetBank==oldPrimary){
                throw new AppException(ErrorCode.LINKEDBANK_IS_PRIMARIED_ALREADY);
            }
            oldPrimary.setPrimary(false);
            linkedBankAccountRepository.save(oldPrimary);
        });


        targetBank.setPrimary(true);
        redisTemplate.delete("PROFILE:" + accountId);
        redisTemplate.delete("BANKS:" + accountId);
        linkedBankAccountRepository.save(targetBank);

        return "Đã đổi tài khoản ngân hàng mặc định thành công!";
    }


    @Transactional
    public String deleteLinkedBank(String accountId, String bankId) {
        Wallet wallet = getWalletInfo(accountId);

        LinkedBankAccount bankAccount = linkedBankAccountRepository.findByIdAndWalletId(bankId, wallet.getId())
                .orElseThrow(() -> new AppException(ErrorCode.BANK_ACCOUNT_NOT_FOUND));

        if (bankAccount.isPrimary()) {
            throw new AppException(ErrorCode.CANNOT_DELETE_DEFAULT_BANK);
        }

        linkedBankAccountRepository.delete(bankAccount);
        redisTemplate.delete("PROFILE:" + accountId);
        redisTemplate.delete("BANKS:" + accountId);
        return "Hủy liên kết ngân hàng thành công!";
    }
//---------INTERNAL
    @Transactional(readOnly = true)
    public InternalWalletResponse getWalletByCustomerId(String customerId) {
        Wallet wallet = walletRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        return mapToInternalDto(wallet);
    }
    @Transactional(readOnly = true)
    public InternalWalletResponse getWalletByAccountIdInternal(String accountId) {
        Customer customer = customerRepository.findAllByAccountId(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND));
        return getWalletByCustomerId(customer.getId());
    }
    private InternalWalletResponse mapToInternalDto(Wallet wallet) {
        String customerId = null;
        String accountId = null;

        if (wallet.getCustomer() != null) {
            customerId = wallet.getCustomer().getId();
            accountId = wallet.getCustomer().getAccountId();
        }
        Customer customer = customerRepository.findByAccountId(accountId);
        InternalWalletResponse response = InternalWalletResponse.builder()
                .id(wallet.getId())
                .balance(wallet.getBalance())
                .frozenBalance(wallet.getFrozenBalance())
                .currency(wallet.getCurrency())
                .tier(wallet.getTier())
                .status(wallet.getStatus())
                .customerId(customerId)
                .accountId(accountId)
                .customerName(customer != null ? customer.getFullName() : null)
                .phoneNumber(customer != null ? customer.getPhoneNumber() : null)
                .build();

        linkedBankAccountRepository.findByWalletIdAndIsPrimaryTrue(wallet.getId())
                .ifPresent(bank -> {
                    response.setPrimaryBankCode(bank.getBankCode());
                    response.setPrimaryAccountNumber(bank.getAccountNumber());
                    response.setPrimaryAccountName(bank.getAccountName());
                });

        return response;
    }

    public InternalWalletResponse getWalletByIdInternal(String walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        return mapToInternalDto(wallet);
    }

    @Transactional
    public BigDecimal deductBalance(String walletId, BigDecimal amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new AppException(ErrorCode.INSUFFICIENT_FUNDS);
        }

        int rowsAffected = walletRepository.deductBalanceSafely(walletId, amount);

        if (rowsAffected == 0) {
            throw new AppException(ErrorCode.INSUFFICIENT_FUNDS);
        }
        redisTemplate.delete("PROFILE:" + wallet.getCustomer().getAccountId());
        redisTemplate.delete("BANKS:" + wallet.getCustomer().getAccountId());
        return walletRepository.findById(walletId).get().getBalance();
    }


    @Transactional
    public BigDecimal addBalance(String walletId, BigDecimal amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));

        // Kiểm tra hạn mức số dư ví tối đa theo cấu hình hệ thống
        BigDecimal maxWalletLimit = configHelper.getBigDecimal("WALLET_DEFAULT_LIMIT", new BigDecimal("50000000"));
        BigDecimal currentBal = wallet.getBalance() != null ? wallet.getBalance() : BigDecimal.ZERO;
        BigDecimal projectedBalance = currentBal.add(amount != null ? amount : BigDecimal.ZERO);
        if (projectedBalance.compareTo(maxWalletLimit) > 0) {
            log.warn("Ví {} cộng {} VND làm số dư {} vượt trần hạn mức {}",
                    walletId, amount, projectedBalance, maxWalletLimit);
            throw new AppException(ErrorCode.WALLET_BALANCE_LIMIT_EXCEEDED);
        }

        int rowsAffected = walletRepository.addBalanceSafely(walletId, amount);

        if (rowsAffected == 0) {
            throw new AppException(ErrorCode.INSUFFICIENT_FUNDS);
        }
        redisTemplate.delete("PROFILE:" + wallet.getCustomer().getAccountId());
        redisTemplate.delete("BANKS:" + wallet.getCustomer().getAccountId());
        return walletRepository.findById(walletId).get().getBalance();
    }

    @Transactional
    public String freezeBalance(String walletId,BigDecimal amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new AppException(ErrorCode.INSUFFICIENT_FUNDS);
        }

        int rowsAffected = walletRepository.freezeBalanceSafely(walletId, amount);
        if (rowsAffected == 0) {
            throw new AppException(ErrorCode.INSUFFICIENT_FUNDS);
        }
        redisTemplate.delete("PROFILE:" + wallet.getCustomer().getAccountId());
        redisTemplate.delete("BANKS:" + wallet.getCustomer().getAccountId());
        return "Đóng băng số dư thành công!";
    }
    @Transactional(readOnly = true)
    public InternalWalletResponse getWalletByPhoneNumber(String phoneNumber) {
        Customer customer = customerRepository.findByPhoneNumber(phoneNumber);
        if (customer == null) {
            throw new AppException(ErrorCode.CUSTOMER_PROFILE_NOT_FOUND);
        }

        Wallet wallet = walletRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));

        // Chặn chuyển tiền nếu ví người nhận đang bị khóa
        if (!"ACTIVE".equals(wallet.getStatus())) {
            throw new AppException(ErrorCode.WALLET_ALREADY_BLOCKED);
        }
        return mapToInternalDto(wallet);
    }

}