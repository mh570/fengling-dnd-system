package com.fengling.remote.service;

import com.fengling.remote.entity.SysLog;
import com.fengling.remote.repository.SysLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 系统日志服务
 * - Redis 缓存最近 500 条日志（实时读取）
 * - MySQL 持久化所有日志
 * - 定时清理 7 天前的旧日志
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysLogService {

    private final SysLogRepository sysLogRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String REDIS_KEY_LOGS = "system:logs:recent";
    private static final int REDIS_MAX_LOGS = 500;

    /**
     * 添加日志
     */
    public void addLog(String level, String module, String message, String detail) {
        SysLog sysLog = new SysLog();
        sysLog.setLevel(level.toUpperCase());
        sysLog.setModule(module);
        sysLog.setMessage(message);
        sysLog.setDetail(detail);
        sysLog.setTimestamp(LocalDateTime.now());

        // 异步入库（避免阻塞业务线程）
        try {
            sysLogRepository.save(sysLog);
        } catch (Exception e) {
            log.error("日志入库失败", e);
        }

        // 写入 Redis 缓存
        try {
            redisTemplate.opsForList().rightPush(REDIS_KEY_LOGS, sysLog);
            // 限制列表长度
            Long size = redisTemplate.opsForList().size(REDIS_KEY_LOGS);
            if (size != null && size > REDIS_MAX_LOGS) {
                redisTemplate.opsForList().trim(REDIS_KEY_LOGS, size - REDIS_MAX_LOGS, -1);
            }
            redisTemplate.expire(REDIS_KEY_LOGS, 1, TimeUnit.HOURS);
        } catch (Exception e) {
            log.error("日志写入 Redis 失败", e);
        }

        // 输出到 SLF4J
        switch (level.toUpperCase()) {
            case "ERROR" -> log.error("[{}] {}", module, message);
            case "WARN" -> log.warn("[{}] {}", module, message);
            case "DEBUG" -> log.debug("[{}] {}", module, message);
            default -> log.info("[{}] {}", module, message);
        }
    }

    /**
     * 获取最近日志（优先从 Redis 读）
     */
    public List<SysLog> getRecentLogs() {
        try {
            List<Object> cached = redisTemplate.opsForList().range(REDIS_KEY_LOGS, 0, -1);
            if (cached != null && !cached.isEmpty()) {
                return cached.stream()
                        .filter(o -> o instanceof SysLog)
                        .map(o -> (SysLog) o)
                        .toList();
            }
        } catch (Exception e) {
            log.warn("从 Redis 读取日志失败，回退到数据库", e);
        }
        // 回退到数据库
        return sysLogRepository.findTop50ByOrderByTimestampDesc();
    }

    /**
     * 分页查询日志
     */
    public Page<SysLog> getLogs(String level, String module, int page, int pageSize) {
        return sysLogRepository.findFiltered(
                level != null && !level.isBlank() && !level.equals("all") ? level.toUpperCase() : null,
                module != null && !module.isBlank() && !module.equals("all") ? module : null,
                null,
                LocalDateTime.now(),
                PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"))
        );
    }

    /**
     * 获取统计信息
     */
    public List<Object[]> getStats() {
        return sysLogRepository.countByLevelSince(LocalDateTime.now().minusHours(24));
    }

    /**
     * 清理 7 天前的日志（每天凌晨 3 点执行）
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanOldLogs() {
        try {
            long deleted = sysLogRepository.deleteByTimestampBefore(LocalDateTime.now().minusDays(7));
            if (deleted > 0) {
                log.info("清理过期日志: {} 条", deleted);
            }
        } catch (Exception e) {
            log.error("清理过期日志失败", e);
        }
    }

    /**
     * 清空所有日志
     */
    public void cleanAllLogs() {
        try {
            sysLogRepository.deleteAllLogs();
            redisTemplate.delete(REDIS_KEY_LOGS);
        } catch (Exception e) {
            log.error("清空日志失败", e);
        }
    }
}
