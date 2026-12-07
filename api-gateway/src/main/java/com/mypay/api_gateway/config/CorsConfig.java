package com.mypay.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collections;

@Configuration
public class CorsConfig {

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration corsConfig = new CorsConfiguration();

        // Cho phép các domain Frontend gọi API (Ở đây là Vite mặc định)
        corsConfig.setAllowedOrigins(Collections.singletonList("http://localhost:5173"));
        // Nếu muốn cho phép tất cả trong lúc dev, có thể dùng: corsConfig.setAllowedOriginPatterns(Collections.singletonList("*"));

        // Cho phép các method HTTP
        corsConfig.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));

        // Cho phép các header từ client gửi lên
        corsConfig.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept"));

        // Cho phép gửi cookie/token xác thực
        corsConfig.setAllowCredentials(true);

        // Thời gian cache cấu hình CORS (1 giờ)
        corsConfig.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Áp dụng cấu hình CORS cho toàn bộ API đi qua Gateway
        source.registerCorsConfiguration("/**", corsConfig);

        return new CorsWebFilter(source);
    }
}