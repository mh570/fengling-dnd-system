package com.fengling.remote.config;

import com.fengling.remote.service.AuthService;
import com.fengling.remote.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // 跳过不需要认证的公共路径
        return path.startsWith("/api/auth/") ||
               path.startsWith("/api/music/") ||
               path.startsWith("/api/chat/") ||
               path.startsWith("/api/emotional/") ||
               // DND 流式接口跳过认证（SSE 使用 query param 传 token）
               path.equals("/api/dnd/chat") ||
               path.equals("/api/dnd/chat/npc") ||
               path.startsWith("/api/ai-characters/") ||
               path.startsWith("/api/scene-model-config/") ||
               path.startsWith("/api/dnd-rules/") ||
               path.startsWith("/actuator/") ||
               path.startsWith("/resources/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        String token = null;

        // 优先从 Authorization header 获取 token
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }
        // 如果 header 没有，则从 query parameter 获取（用于 SSE 连接）
        if (token == null || token.isBlank()) {
            token = request.getParameter("token");
        }

        if (token != null && !token.isBlank()) {
            try {
                if (jwtUtil.validateToken(token)) {
                    String username = jwtUtil.getUsernameFromToken(token);
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(
                                    username, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (Exception e) {
                log.warn("JWT 验证失败: {}", e.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }
}
