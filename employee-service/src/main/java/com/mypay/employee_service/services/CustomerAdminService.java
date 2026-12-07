package com.mypay.employee_service.services;

import com.mypay.employee_service.clients.CustomerServiceClient;
import com.mypay.employee_service.clients.IdentityServiceClient;
import com.mypay.employee_service.clients.LoanServiceClient;
import com.mypay.employee_service.dtos.client.CustomerDetailDto;
import com.mypay.employee_service.dtos.client.CustomerProfile360Dto;
import com.mypay.employee_service.dtos.client.LoanDetailDto;
import com.mypay.employee_service.dtos.client.UserAccountDto;
import com.mypay.employee_service.dtos.request.CustomerFilterRequest;
import com.mypay.employee_service.dtos.response.Customer360Response;
import com.mypay.employee_service.dtos.response.CustomerSummaryResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerAdminService {

    private final IdentityServiceClient identityServiceClient;
    private final CustomerServiceClient customerServiceClient;
    private final LoanServiceClient loanServiceClient;

    public List<CustomerSummaryResponse> getAllCustomers(CustomerFilterRequest filterRequest) {
        // 1. Lấy danh sách tài khoản từ identity-service (gọi nội bộ)
        List<UserAccountDto> accounts = new ArrayList<>();
        try {
            var res = identityServiceClient.getAllAccounts();
            if (res != null && res.getData() != null) {
                accounts = res.getData();
            }
        } catch (Exception e) {
            log.error("Lỗi khi gọi identity-service lấy danh sách users: {}", e.getMessage());
        }

        // 2. Lấy danh sách hồ sơ khách hàng từ customer-service (gọi nội bộ)
        List<CustomerDetailDto> customerDetails = new ArrayList<>();
        try {
            var res = customerServiceClient.getAllCustomers();
            if (res != null && res.getData() != null) {
                customerDetails = res.getData();
            }
        } catch (Exception e) {
            log.error("Lỗi khi gọi customer-service lấy danh sách customers: {}", e.getMessage());
        }

        // 3. Hợp nhất dữ liệu trực tiếp bằng DTO (không dùng cấu trúc dữ liệu Map)
        List<CustomerSummaryResponse> allCustomers = new ArrayList<>();
        List<String> processedAccountIds = new ArrayList<>();

        // 3.1. Duyệt qua accounts từ identity-service
        for (UserAccountDto acc : accounts) {
            if (isStaffOnlyAccount(acc)) {
                continue; // Loại trừ nhân viên nội bộ (Admin, Thẩm định, Duyệt, Kế toán)
            }

            CustomerDetailDto cust = findCustomerDetailByAccountId(customerDetails, acc.getId());

            String fullName = (cust != null && cust.getFullName() != null && !cust.getFullName().isBlank())
                    ? cust.getFullName()
                    : (acc.getFullName() != null ? acc.getFullName() : acc.getUsername());

            String avatar = (acc.getAvatar() != null && !acc.getAvatar().isBlank())
                    ? acc.getAvatar()
                    : (cust != null ? cust.getAvatarUrl() : null);

            String customerKyc = (cust != null && cust.getKycStatus() != null)
                    ? cust.getKycStatus()
                    : "UNVERIFIED";

            BigDecimal balance = (cust != null && cust.getWalletBalance() != null)
                    ? cust.getWalletBalance()
                    : BigDecimal.ZERO;

            String walletStatus = (cust != null && cust.getWalletStatus() != null)
                    ? cust.getWalletStatus()
                    : "NOT_CREATED";

            CustomerSummaryResponse summary = CustomerSummaryResponse.builder()
                    .accountId(acc.getId())
                    .customerId(cust != null ? cust.getCustomerId() : null)
                    .username(acc.getUsername())
                    .fullName(fullName)
                    .email(acc.getEmail())
                    .phoneNumber(cust != null ? cust.getPhoneNumber() : null)
                    .avatar(avatar)
                    .accountStatus(acc.getStatus() != null ? acc.getStatus() : "ACTIVE")
                    .isLocked(acc.isLocked())
                    .kycStatus(customerKyc)
                    .walletBalance(balance)
                    .walletStatus(walletStatus)
                    .idCardNumber(cust != null ? cust.getIdCardNumber() : null)
                    .createdAt(parseDateTime(acc.getCreatedAt()))
                    .build();

            allCustomers.add(summary);
            processedAccountIds.add(acc.getId());
        }

        // 3.2. Dự phòng: Nếu customer-service có khách hàng chưa có trong accounts (hoặc call identity bị lỗi)
        for (CustomerDetailDto cust : customerDetails) {
            if (cust.getAccountId() != null && !processedAccountIds.contains(cust.getAccountId())) {
                CustomerSummaryResponse summary = CustomerSummaryResponse.builder()
                        .accountId(cust.getAccountId())
                        .customerId(cust.getCustomerId())
                        .username(cust.getPhoneNumber() != null ? cust.getPhoneNumber() : "User_" + cust.getCustomerId())
                        .fullName(cust.getFullName() != null ? cust.getFullName() : "Khách hàng")
                        .email(null)
                        .phoneNumber(cust.getPhoneNumber())
                        .avatar(cust.getAvatarUrl())
                        .accountStatus("ACTIVE")
                        .isLocked(false)
                        .kycStatus(cust.getKycStatus() != null ? cust.getKycStatus() : "UNVERIFIED")
                        .walletBalance(cust.getWalletBalance() != null ? cust.getWalletBalance() : BigDecimal.ZERO)
                        .walletStatus(cust.getWalletStatus() != null ? cust.getWalletStatus() : "NOT_CREATED")
                        .idCardNumber(cust.getIdCardNumber())
                        .createdAt(cust.getCreatedAt())
                        .build();

                allCustomers.add(summary);
                processedAccountIds.add(cust.getAccountId());
            }
        }

        // 4. Lọc dữ liệu theo CustomerFilterRequest DTO
        List<CustomerSummaryResponse> filteredResult = new ArrayList<>();
        String search = (filterRequest != null) ? filterRequest.getSearch() : null;
        String kycStatus = (filterRequest != null) ? filterRequest.getKycStatus() : null;
        String accountStatus = (filterRequest != null) ? filterRequest.getAccountStatus() : null;

        for (CustomerSummaryResponse summary : allCustomers) {
            boolean matchSearch = true;
            if (search != null && !search.isBlank()) {
                String s = search.trim().toLowerCase();
                matchSearch = (summary.getFullName() != null && summary.getFullName().toLowerCase().contains(s)) ||
                              (summary.getUsername() != null && summary.getUsername().toLowerCase().contains(s)) ||
                              (summary.getEmail() != null && summary.getEmail().toLowerCase().contains(s)) ||
                              (summary.getPhoneNumber() != null && summary.getPhoneNumber().toLowerCase().contains(s)) ||
                              (summary.getAccountId() != null && summary.getAccountId().toLowerCase().contains(s));
            }

            boolean matchKyc = true;
            if (kycStatus != null && !kycStatus.isBlank() && !"ALL".equalsIgnoreCase(kycStatus)) {
                matchKyc = kycStatus.equalsIgnoreCase(summary.getKycStatus());
            }

            boolean matchAccount = true;
            if (accountStatus != null && !accountStatus.isBlank() && !"ALL".equalsIgnoreCase(accountStatus)) {
                matchAccount = accountStatus.equalsIgnoreCase(summary.getAccountStatus());
            }

            if (matchSearch && matchKyc && matchAccount) {
                filteredResult.add(summary);
            }
        }

        // Sắp xếp theo ngày tạo mới nhất
        filteredResult.sort((a, b) -> {
            if (a.getCreatedAt() == null) return 1;
            if (b.getCreatedAt() == null) return -1;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });

        return filteredResult;
    }

    public Customer360Response getCustomer360(String accountId) {
        // 1. Lấy thông tin tài khoản từ identity-service (gọi nội bộ)
        UserAccountDto accountInfo = null;
        try {
            var res = identityServiceClient.getAccountById(accountId);
            if (res != null && res.getData() != null && res.getCode() == 1000) {
                accountInfo = res.getData();
            }
        } catch (Exception e) {
            log.warn("Không tìm thấy user theo id trực tiếp, thử quét danh sách: {}", e.getMessage());
        }

        if (accountInfo == null) {
            try {
                var allUsersRes = identityServiceClient.getAllAccounts();
                if (allUsersRes != null && allUsersRes.getData() != null) {
                    accountInfo = allUsersRes.getData().stream()
                            .filter(a -> accountId.equals(a.getId()))
                            .findFirst()
                            .orElse(null);
                }
            } catch (Exception ex) {
                log.error("Lỗi lấy accountInfo dự phòng cho Customer 360: {}", ex.getMessage());
            }
        }

        // 2. Lấy hồ sơ cá nhân + ví + KYC từ customer-service (gọi nội bộ)
        CustomerProfile360Dto profileInfo = null;
        try {
            var res = customerServiceClient.getCustomerProfile360(accountId);
            if (res != null && res.getData() != null) {
                profileInfo = res.getData();
            }
        } catch (Exception e) {
            log.error("Lỗi lấy profileInfo cho Customer 360: {}", e.getMessage());
        }

        // 3. Lấy lịch sử vay từ loan-service (gọi nội bộ)
        List<LoanDetailDto> loans = Collections.emptyList();
        try {
            var res = loanServiceClient.getLoansByCustomer(accountId);
            if (res != null && res.getData() != null) {
                loans = res.getData();
            }
        } catch (Exception e) {
            log.error("Lỗi lấy loan history cho Customer 360: {}", e.getMessage());
        }

        // 4. Tính toán các chỉ số tài chính tổng hợp
        int totalLoans = loans.size();
        int activeLoans = (int) loans.stream()
                .filter(l -> "ACTIVE".equals(l.getStatus()) || "DISBURSED".equals(l.getStatus()))
                .count();

        BigDecimal totalDisbursed = loans.stream()
                .filter(l -> "ACTIVE".equals(l.getStatus()) || "CLOSED".equals(l.getStatus()) || "DISBURSED".equals(l.getStatus()))
                .map(LoanDetailDto::getPrincipalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutstanding = loans.stream()
                .filter(l -> "ACTIVE".equals(l.getStatus()))
                .map(LoanDetailDto::getOutstandingPrincipal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int worstDebtGroup = loans.stream()
                .map(LoanDetailDto::getDebtGroup)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(1);

        return Customer360Response.builder()
                .account(accountInfo)
                .profile(profileInfo)
                .loans(loans)
                .totalLoans(totalLoans)
                .activeLoans(activeLoans)
                .totalDisbursed(totalDisbursed)
                .totalOutstanding(totalOutstanding)
                .worstDebtGroup(worstDebtGroup)
                .build();
    }

    public boolean toggleLockCustomer(String accountId) {
        return toggleLockCustomer(accountId, null);
    }

    public boolean toggleLockCustomer(String accountId, Boolean targetLocked) {
        try {
            var res = identityServiceClient.toggleLockUser(accountId, targetLocked);
            if (res != null && res.getData() != null) {
                return res.getData();
            }
        } catch (Exception e) {
            log.error("Lỗi toggle lock user {}: {}", accountId, e.getMessage());
        }
        return false;
    }

    private CustomerDetailDto findCustomerDetailByAccountId(List<CustomerDetailDto> list, String accountId) {
        if (list == null || accountId == null) return null;
        for (CustomerDetailDto item : list) {
            if (accountId.equals(item.getAccountId())) {
                return item;
            }
        }
        return null;
    }

    private boolean isStaffOnlyAccount(UserAccountDto acc) {
        if (acc == null || acc.getRoles() == null || acc.getRoles().isEmpty()) {
            return false;
        }
        boolean hasUserRole = acc.getRoles().contains("USER") || acc.getRoles().contains("ROLE_USER");
        if (hasUserRole) {
            return false;
        }
        for (String role : acc.getRoles()) {
            String r = role.toUpperCase();
            if (r.contains("ADMIN") || r.contains("APPRAISER") || r.contains("APPROVER") || r.contains("ACCOUNTANT")) {
                return true;
            }
        }
        return false;
    }

    private LocalDateTime parseDateTime(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        try {
            return LocalDateTime.parse(dateStr);
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(dateStr, java.time.format.DateTimeFormatter.ISO_DATE_TIME);
            } catch (Exception ex) {
                return null;
            }
        }
    }
}
