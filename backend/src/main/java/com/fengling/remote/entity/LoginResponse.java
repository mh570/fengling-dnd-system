package com.fengling.remote.entity;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应实体
 */
@Data
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String username;
    private long expiresAt;
}
