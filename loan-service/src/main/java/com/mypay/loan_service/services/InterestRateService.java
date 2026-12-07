package com.mypay.loan_service.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.loan_service.Exception.AppException;
import com.mypay.loan_service.Exception.ErrorCode;
import com.mypay.loan_service.dtos.request.InterestRateConfigRequest;
import com.mypay.loan_service.entities.InterestRateConfig;
import com.mypay.loan_service.repositories.InterestRateConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterestRateService {
    private final InterestRateConfigRepository rateRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private static final String CACHE_KEY = "INTEREST_RATES:ACTIVE";

    @Transactional
    public String createRateConfig(InterestRateConfigRequest request) {
        InterestRateConfig config = InterestRateConfig.builder()
                .interestRate(request.getInterestRate())
                .maxTermMonths(request.getMaxTermMonths())
                .minTermMonths(request.getMinTermMonths())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .minAmount(request.getMinAmount())
                .maxAmount(request.getMaxAmount())
                .isActive(true)
                .tierName(request.getTierName())
                .build();

        rateRepository.save(config);
        redisTemplate.delete(CACHE_KEY); // Xóa cache khi có thay đổi
        return "Create success";
    }
    public List<InterestRateConfig> getActiveRates() {
        try {
            String cached = redisTemplate.opsForValue().get(CACHE_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, objectMapper.getTypeFactory().constructCollectionType(List.class, InterestRateConfig.class));
            }
        } catch (Exception e) {
            log.error("Lỗi đọc cache lãi suất");
        }

        List<InterestRateConfig> rates = rateRepository.findAllByIsActiveTrue();
        try {
            redisTemplate.opsForValue().set(CACHE_KEY, objectMapper.writeValueAsString(rates), 24, TimeUnit.HOURS);
        } catch (Exception e) {}

        return rates;
    }

    public BigDecimal calculateInterestRate(BigDecimal approvedAmount, Integer termMonths) {
        return rateRepository.findApplicableRate(approvedAmount, termMonths)
                .map(InterestRateConfig::getInterestRate)
                .orElse(new BigDecimal("16.0"));
    }

    @Transactional
    public String updateRateConfig(String id,InterestRateConfigRequest request){
        InterestRateConfig interestRateConfig = rateRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION));
        interestRateConfig.setInterestRate(request.getInterestRate());
        interestRateConfig.setUpdatedAt(LocalDateTime.now());
        interestRateConfig.setMinAmount(request.getMinAmount());
        interestRateConfig.setMaxAmount(request.getMaxAmount());
        interestRateConfig.setMinTermMonths(request.getMinTermMonths());
        interestRateConfig.setMaxTermMonths(request.getMaxTermMonths());
        rateRepository.save(interestRateConfig);
        redisTemplate.delete(CACHE_KEY);
        return "Update success";
    }
    @Transactional
    public String deleteRateConfig(String id) {
        InterestRateConfig existing = rateRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION));
        rateRepository.delete(existing);
        redisTemplate.delete(CACHE_KEY);
        return "Đã xóa cấu hình lãi suất thành công!";
    }

}
