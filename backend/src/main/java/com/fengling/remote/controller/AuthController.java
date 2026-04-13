package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.LoginRequest;
import com.fengling.remote.entity.LoginResponse;
import com.fengling.remote.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 登录
     */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            LoginResponse response = authService.login(request);
            return ApiResponse.success("登录成功", response);
        } catch (RuntimeException e) {
            return ApiResponse.error(401, e.getMessage());
        }
    }

    /**
     * 验证 Token 是否有效（用于前端自动登录检查）
     */
    @GetMapping("/verify")
    public ApiResponse<String> verify(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ApiResponse.unauthorized("Token 无效");
        }
        String token = authHeader.substring(7);
        if (authService.validateToken(token)) {
            String username = authService.getUsernameFromToken(token);
            return ApiResponse.success(username);
        }
        return ApiResponse.unauthorized("Token 已过期或无效");
    }
}
