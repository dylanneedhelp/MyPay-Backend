package com.mypay.employee_service.dtos.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserAccountDto {
    private String id;
    private String username;
    private String fullName;
    private String email;
    private String avatar;

    @com.fasterxml.jackson.annotation.JsonProperty("active")
    @JsonAlias({"active", "isActive", "is_active"})
    private Boolean isActive = true;

    @com.fasterxml.jackson.annotation.JsonProperty("isLocked")
    @JsonAlias({"locked", "isLocked", "is_locked"})
    private Boolean isLocked = false;

    private String status;
    private Set<String> roles;

    @JsonAlias({"createdAt", "created_at"})
    private String createdAt;

    public boolean isActive() {
        return isActive != null && isActive;
    }

    public boolean isLocked() {
        return isLocked != null && isLocked;
    }
}
