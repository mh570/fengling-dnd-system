package com.fengling.remote.service;

import com.fengling.remote.entity.LoginRequest;
import com.fengling.remote.entity.LoginResponse;
import com.fengling.remote.entity.User;
import com.fengling.remote.repository.UserRepository;
import com.fengling.remote.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务
 * - 用户信息存储在 MySQL
 * - 登录锁定/失败计数存储在 Redis
 * - 登录成功后下发 JWT Token，7 天内自动登录
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${admin.username}")
    private String adminUsername;

    @Value("${admin.password}")
    private String adminPassword;

    @Value("${security.login.max-fail-attempts:4}")
    private int maxFailAttempts;

    @Value("${security.login.lock-duration:86400000}")
    private long lockDuration;

    /** 首次启动时初始化管理员账号 */
    public void initAdminUser() {
        if (!userRepository.existsByUsername(adminUsername)) {
            User admin = User.builder()
                    .username(adminUsername)
                    .password(passwordEncoder.encode(adminPassword))
                    .nickname("管理员")
                    .enabled(true)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            userRepository.save(admin);
            log.info("默认管理员账号已创建: {}", adminUsername);
        }
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();

        // Redis 检查是否锁定
        checkLocked(username);

        // 从数据库查找用户
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    recordFailure(username);
                    return new RuntimeException("用户名或密码错误");
                });

        // 校验用户状态
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new RuntimeException("账号已被禁用");
        }

        // 校验密码（BCrypt 比对）
        if (!passwordEncoder.matches(password, user.getPassword())) {
            recordFailure(username);
            String failCountKey = "login:fail:" + username;
            String countStr = redisTemplate.opsForValue().get(failCountKey);
            int failCount = countStr == null ? 0 : Integer.parseInt(countStr);
            int remaining = maxFailAttempts - failCount;
            if (remaining <= 0) {
                throw new RuntimeException("密码错误次数过多，账号已被锁定 1 天");
            }
            throw new RuntimeException("用户名或密码错误，剩余尝试次数：" + remaining);
        }

        // 登录成功，清除 Redis 失败记录
        redisTemplate.delete("login:fail:" + username);
        redisTemplate.delete("login:lock:" + username);

        String token = jwtUtil.generateToken(username);
        long expiresAt = System.currentTimeMillis() + jwtUtil.getExpiration();

        // 将 Token 存入 Redis（用于在线管理和强制下线）
        redisTemplate.opsForValue().set("token:" + username, token,
                jwtUtil.getExpiration(), TimeUnit.MILLISECONDS);

        log.info("用户 [{}] 登录成功，Token 已生成", username);
        return new LoginResponse(token, username, expiresAt);
    }

    private void checkLocked(String username) {
        String lockKey = "login:lock:" + username;
        String locked = redisTemplate.opsForValue().get(lockKey);
        if (locked != null) {
            Long ttl = redisTemplate.getExpire(lockKey, TimeUnit.MILLISECONDS);
            if (ttl != null && ttl > 0) {
                long remainHours = ttl / 1000 / 60 / 60;
                long remainMins = (ttl / 1000 / 60) % 60;
                throw new RuntimeException(
                        String.format("账号已被锁定，请在 %d 小时 %d 分钟后再试", remainHours, remainMins));
            }
        }
    }

    private void recordFailure(String username) {
        String failCountKey = "login:fail:" + username;
        Long count = redisTemplate.opsForValue().increment(failCountKey);
        if (count != null) {
            redisTemplate.expire(failCountKey, lockDuration, TimeUnit.MILLISECONDS);
            if (count >= maxFailAttempts) {
                redisTemplate.opsForValue().set("login:lock:" + username, "locked",
                        lockDuration, TimeUnit.MILLISECONDS);
                log.warn("用户 [{}] 登录失败次数达到上限，已锁定 1 天", username);
            }
        }
        log.warn("用户 [{}] 登录失败，当前失败次数: {}", username, count);
    }

    public boolean validateToken(String token) {
        return jwtUtil.validateToken(token);
    }

    public String getUsernameFromToken(String token) {
        return jwtUtil.getUsernameFromToken(token);
    }
}
