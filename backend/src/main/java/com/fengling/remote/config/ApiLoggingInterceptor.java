package com.fengling.remote.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * API 调用日志拦截器
 * 记录每个 API 请求的数据库连接信息
 */
@Slf4j
@Component
public class ApiLoggingInterceptor implements HandlerInterceptor {

    @Autowired
    private DataSource dataSource;
    
    @Autowired
    private Environment env;
    
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        String clientIp = getClientIp(request);
        String timestamp = LocalDateTime.now().format(formatter);
        
        // 获取数据库信息
        String dbInfo = getDatabaseInfo();
        
        // 记录 API 调用日志
        log.info("[API-CALL] [{}] {} {} | Client: {} | {}", timestamp, method, uri, clientIp, dbInfo);
        
        // 将请求开始时间存入 request 属性，用于计算耗时
        request.setAttribute("startTime", System.currentTimeMillis());
        
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
        // postHandle 在 controller 方法执行后执行，但在视图渲染前
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        Long startTime = (Long) request.getAttribute("startTime");
        long duration = startTime != null ? System.currentTimeMillis() - startTime : 0;
        
        String uri = request.getRequestURI();
        String method = request.getMethod();
        int status = response.getStatus();
        String timestamp = LocalDateTime.now().format(formatter);
        
        if (ex != null) {
            log.error("[API-ERROR] [{}] {} {} | Status: {} | Duration: {}ms | Error: {}", 
                    timestamp, method, uri, status, duration, ex.getMessage());
        } else {
            log.info("[API-DONE] [{}] {} {} | Status: {} | Duration: {}ms", 
                    timestamp, method, uri, status, duration);
        }
    }
    
    /**
     * 获取数据库连接信息
     */
    private String getDatabaseInfo() {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            String url = metaData.getURL();
            String dbName = extractDbName(url);
            String dbProduct = metaData.getDatabaseProductName();
            String dbVersion = metaData.getDatabaseProductVersion();
            
            return String.format("DB: %s | Name: %s | Product: %s", 
                    maskUrl(url), dbName, dbProduct);
        } catch (Exception e) {
            return "DB: [Error: " + e.getMessage() + "]";
        }
    }
    
    /**
     * 从 JDBC URL 中提取数据库名
     */
    private String extractDbName(String url) {
        if (url == null) return "unknown";
        // 处理 MySQL URL: jdbc:mysql://host:port/dbname?params
        int lastSlash = url.lastIndexOf('/');
        if (lastSlash > 0) {
            String afterSlash = url.substring(lastSlash + 1);
            int questionMark = afterSlash.indexOf('?');
            if (questionMark > 0) {
                return afterSlash.substring(0, questionMark);
            }
            return afterSlash;
        }
        return "unknown";
    }
    
    /**
     * 隐藏 URL 中的敏感信息
     */
    private String maskUrl(String url) {
        if (url == null) return "unknown";
        // 只保留 jdbc:mysql://host:port 部分
        int lastSlash = url.lastIndexOf('/');
        if (lastSlash > 0) {
            return url.substring(0, lastSlash) + "/***";
        }
        return url;
    }
    
    /**
     * 获取客户端 IP 地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 如果有多级代理，取第一个 IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
