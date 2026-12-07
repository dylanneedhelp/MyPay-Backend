package com.mypay.identity.controllers;

import com.mypay.identity.dtos.Response.ApiResponse;
import com.mypay.identity.dtos.Response.UserResponse;
import com.mypay.identity.services.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final AccountService accountService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        List<UserResponse> users = accountService.getAll();
        return ResponseEntity.ok(ApiResponse.<List<UserResponse>>builder()
                .code(1000)
                .message("Fetch all users successfully")
                .data(users)
                .build());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable String userId) {
        UserResponse user = accountService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                .code(1000)
                .message("Fetch user successfully")
                .data(user)
                .build());
    }

    @PutMapping("/{userId}/toggle-lock")
    public ResponseEntity<ApiResponse<Boolean>> toggleLockUser(
            @PathVariable String userId,
            @RequestParam(required = false) Boolean targetLocked) {
        boolean isLocked = accountService.toggleLockUser(userId, targetLocked);
        return ResponseEntity.ok(ApiResponse.<Boolean>builder()
                .code(1000)
                .message(isLocked ? "Đã khóa tài khoản người dùng" : "Đã mở khóa tài khoản người dùng")
                .data(isLocked)
                .build());
    }
}
