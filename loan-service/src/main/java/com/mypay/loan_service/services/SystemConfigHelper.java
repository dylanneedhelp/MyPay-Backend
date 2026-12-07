package com.mypay.loan_service.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Helper đọc tham số cấu hình động toàn hệ thống từ Redis Cache (tốc độ sub-millisecond).
 * Tự động đồng bộ ngay khi Quản trị viên (Admin) thay đổi trên màn hình /settings.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SystemConfigHelper {

    private final Optional<StringRedisTemplate> redisTemplate;
    private static final String REDIS_SETTING_PREFIX = "system:setting:";

    public String getSettingValue(String key, String defaultValue) {
        if (redisTemplate.isPresent()) {
            try {
                String val = redisTemplate.get().opsForValue().get(REDIS_SETTING_PREFIX + key);
                if (val != null && !val.isBlank()) {
                    return val.trim();
                }
            } catch (Exception e) {
                log.warn("Lỗi đọc Redis key {}: {}", key, e.getMessage());
            }
        }
        return defaultValue;
    }

    public BigDecimal getBigDecimal(String key, BigDecimal defaultValue) {
        String val = getSettingValue(key, null);
        if (val == null) return defaultValue;
        try {
            return new BigDecimal(val);
        } catch (Exception e) {
            log.warn("Không thể parse BigDecimal cho key {}: {}", key, val);
            return defaultValue;
        }
    }

    public Integer getInteger(String key, Integer defaultValue) {
        String val = getSettingValue(key, null);
        if (val == null) return defaultValue;
        try {
            return Integer.parseInt(val);
        } catch (Exception e) {
            log.warn("Không thể parse Integer cho key {}: {}", key, val);
            return defaultValue;
        }
    }

    public Boolean getBoolean(String key, boolean defaultValue) {
        String val = getSettingValue(key, null);
        if (val == null) return defaultValue;
        return Boolean.parseBoolean(val);
    }
}
