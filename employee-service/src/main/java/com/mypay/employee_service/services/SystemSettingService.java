package com.mypay.employee_service.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mypay.employee_service.dtos.request.BatchSettingUpdateRequest;
import com.mypay.employee_service.dtos.request.SystemSettingItemUpdateDto;
import com.mypay.employee_service.dtos.response.SystemSettingResponse;
import com.mypay.employee_service.entities.SettingGroup;
import com.mypay.employee_service.entities.SettingValueType;
import com.mypay.employee_service.entities.SystemSetting;
import com.mypay.employee_service.repositories.SystemSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final AdminAuditLogService auditLogService;
    private final Optional<StringRedisTemplate> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String REDIS_KEY_ALL_SETTINGS = "system:settings:all";
    private static final String REDIS_KEY_SETTING_PREFIX = "system:setting:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    /**
     * Lấy toàn bộ danh sách cấu hình hệ thống (ưu tiên đọc từ Redis Cache)
     */
    public List<SystemSettingResponse> getAllSettings() {
        // 1. Thử đọc từ Redis Cache
        if (redisTemplate.isPresent()) {
            try {
                String cachedJson = redisTemplate.get().opsForValue().get(REDIS_KEY_ALL_SETTINGS);
                if (cachedJson != null && !cachedJson.isBlank()) {
                    return objectMapper.readValue(cachedJson, new TypeReference<List<SystemSettingResponse>>() {});
                }
            } catch (Exception e) {
                log.warn("Không thể đọc cache cấu hình từ Redis: {}", e.getMessage());
            }
        }

        // 2. Đọc từ CSDL
        List<SystemSetting> settings = settingRepository.findAllByOrderBySettingGroupAscIdAsc();
        List<SystemSettingResponse> responses = settings.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        // 3. Nạp lại vào Redis Cache
        if (redisTemplate.isPresent() && !responses.isEmpty()) {
            try {
                String json = objectMapper.writeValueAsString(responses);
                redisTemplate.get().opsForValue().set(REDIS_KEY_ALL_SETTINGS, json, CACHE_TTL);
            } catch (Exception e) {
                log.warn("Không thể lưu cache cấu hình vào Redis: {}", e.getMessage());
            }
        }

        return responses;
    }

    /**
     * Cập nhật hàng loạt tham số cấu hình, ghi nhật ký kiểm toán Diff Log và xóa cache
     */
    @Transactional
    public List<SystemSettingResponse> updateSettings(
            BatchSettingUpdateRequest request,
            String adminUsername,
            String ipAddress) {

        if (request.getSettings() == null || request.getSettings().isEmpty()) {
            return getAllSettings();
        }

        List<SystemSetting> updatedEntities = new ArrayList<>();

        for (SystemSettingItemUpdateDto item : request.getSettings()) {
            SystemSetting setting = settingRepository.findBySettingKey(item.getSettingKey())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy cấu hình với mã: " + item.getSettingKey()));

            String oldValue = setting.getSettingValue();
            String newValue = item.getNewValue().trim();

            // Validate dữ liệu theo kiểu giá trị
            validateSettingValue(setting.getValueType(), newValue, setting.getDisplayName());

            // Nếu giá trị có thay đổi thực sự
            if (!Objects.equals(oldValue, newValue)) {
                setting.setSettingValue(newValue);
                setting.setUpdatedBy(adminUsername);
                setting.setUpdatedAt(LocalDateTime.now());
                settingRepository.save(setting);
                updatedEntities.add(setting);

                // Ghi nhật ký kiểm toán Diff Log
                auditLogService.logAction(
                        adminUsername,
                        "ADMIN",
                        "UPDATE_SYSTEM_SETTING",
                        "SystemSetting",
                        setting.getSettingKey(),
                        oldValue,
                        newValue,
                        ipAddress,
                        request.getReason()
                );
            }
        }

        // Xóa sạch cache Redis để các request tiếp theo nhận giá trị mới ngay lập tức
        evictRedisCache();

        return getAllSettings();
    }

    /**
     * Lấy giá trị chuỗi của một tham số theo Key (có cache Redis)
     */
    public String getSettingValue(String key, String defaultValue) {
        if (redisTemplate.isPresent()) {
            try {
                String cachedVal = redisTemplate.get().opsForValue().get(REDIS_KEY_SETTING_PREFIX + key);
                if (cachedVal != null) {
                    return cachedVal;
                }
            } catch (Exception e) {
                log.warn("Lỗi đọc Redis cho key {}: {}", key, e.getMessage());
            }
        }

        Optional<SystemSetting> opt = settingRepository.findBySettingKey(key);
        if (opt.isPresent()) {
            String val = opt.get().getSettingValue();
            if (redisTemplate.isPresent()) {
                try {
                    redisTemplate.get().opsForValue().set(REDIS_KEY_SETTING_PREFIX + key, val, CACHE_TTL);
                } catch (Exception ignored) {}
            }
            return val;
        }

        return defaultValue;
    }

    public BigDecimal getSettingValueAsBigDecimal(String key, BigDecimal defaultValue) {
        String val = getSettingValue(key, null);
        if (val == null) return defaultValue;
        try {
            return new BigDecimal(val);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public Long getSettingValueAsLong(String key, Long defaultValue) {
        String val = getSettingValue(key, null);
        if (val == null) return defaultValue;
        try {
            return Long.parseLong(val);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public Boolean getSettingValueAsBoolean(String key, Boolean defaultValue) {
        String val = getSettingValue(key, null);
        if (val == null) return defaultValue;
        return Boolean.parseBoolean(val);
    }

    private void validateSettingValue(SettingValueType type, String value, String displayName) {
        switch (type) {
            case CURRENCY:
            case NUMBER:
                try {
                    BigDecimal num = new BigDecimal(value);
                    if (num.compareTo(BigDecimal.ZERO) < 0) {
                        throw new IllegalArgumentException(displayName + " không được là số âm");
                    }
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(displayName + " phải là định dạng số hợp lệ");
                }
                break;
            case PERCENT:
                try {
                    double percent = Double.parseDouble(value);
                    if (percent < 0 || percent > 100) {
                        throw new IllegalArgumentException(displayName + " phải nằm trong khoảng từ 0% đến 100%");
                    }
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(displayName + " phải là số phần trăm hợp lệ");
                }
                break;
            case BOOLEAN:
                if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
                    throw new IllegalArgumentException(displayName + " chỉ nhận giá trị true hoặc false");
                }
                break;
            case STRING:
            default:
                break;
        }
    }

    private void evictRedisCache() {
        if (redisTemplate.isPresent()) {
            try {
                redisTemplate.get().delete(REDIS_KEY_ALL_SETTINGS);
                Set<String> keys = redisTemplate.get().keys(REDIS_KEY_SETTING_PREFIX + "*");
                if (keys != null && !keys.isEmpty()) {
                    redisTemplate.get().delete(keys);
                }
                log.info("🧹 Đã làm sạch Redis cache cho cấu hình hệ thống");
            } catch (Exception e) {
                log.warn("Không thể xóa cache Redis: {}", e.getMessage());
            }
        }
    }

    private SystemSettingResponse mapToResponse(SystemSetting entity) {
        return SystemSettingResponse.builder()
                .id(entity.getId())
                .settingKey(entity.getSettingKey())
                .settingValue(entity.getSettingValue())
                .settingGroup(entity.getSettingGroup())
                .valueType(entity.getValueType())
                .displayName(entity.getDisplayName())
                .description(entity.getDescription())
                .updatedBy(entity.getUpdatedBy())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
