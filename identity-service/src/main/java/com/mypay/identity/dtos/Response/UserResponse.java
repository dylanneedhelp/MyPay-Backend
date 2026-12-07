package com.mypay.identity.dtos.Response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {
    private String id;
    private String username;
    private String fullName;
    private String email;
    private String avatar;
    private boolean isActive;

    @com.fasterxml.jackson.annotation.JsonProperty("isLocked")
    private boolean isLocked;

    private String status;
    private java.util.Set<String> roles;
    private java.time.LocalDateTime createdAt;
}
