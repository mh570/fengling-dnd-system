package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fengling.remote.entity.ProcessInfo;
import com.fengling.remote.entity.ProcessSnapshot;
import com.fengling.remote.repository.ProcessSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 进程数据采集定时任务
 * - Redis 缓存：最新进程列表（实时读取用）
 * - 数据库：进程快照（历史记录）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessCollectorService {

    private final SystemService systemService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ProcessSnapshotRepository snapshotRepository;

    private static final String REDIS_KEY_PROCESSES = "system:processes:latest";
    private static final String REDIS_KEY_TIMESTAMP = "system:processes:timestamp";
    private static final String REDIS_KEY_COUNT = "system:processes:count";

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    /**
     * 每 3 秒采集一次进程数据写入 Redis
     */
    @Scheduled(fixedRate = 3000, initialDelay = 2000)
    public void collectProcessesToRedis() {
        try {
            List<ProcessInfo> processes = systemService.getProcessList("cpu", null);
            long totalMem = systemService.getTotalMemory();

            redisTemplate.opsForValue().set(REDIS_KEY_PROCESSES, processes, 10, TimeUnit.SECONDS);
            redisTemplate.opsForValue().set(REDIS_KEY_TIMESTAMP, System.currentTimeMillis(), 10, TimeUnit.SECONDS);
            redisTemplate.opsForValue().set(REDIS_KEY_COUNT, processes.size(), 10, TimeUnit.SECONDS);

            log.debug("Redis 进程数据更新: {} 个进程", processes.size());
        } catch (Exception e) {
            log.error("进程数据写入 Redis 失败", e);
        }
    }

    /**
     * 每 30 秒采集一次进程数据写入数据库（仅 Top 30 高资源占用进程）
     */
    @Transactional
    @Scheduled(fixedRate = 30000, initialDelay = 5000)
    public void collectProcessesToDb() {
        try {
            List<ProcessInfo> processes = systemService.getProcessList("cpu", null);

            // 只记录 CPU > 0.1% 或内存 > 10MB 的进程
            LocalDateTime now = LocalDateTime.now();
            int saved = 0;
            for (ProcessInfo p : processes) {
                if (p.getCpuPercent() > 0.1 || p.getMemoryBytes() > 10 * 1024 * 1024) {
                    ProcessSnapshot snapshot = new ProcessSnapshot();
                    snapshot.setPid(p.getPid());
                    snapshot.setName(p.getName());
                    snapshot.setCpuPercent(p.getCpuPercent());
                    snapshot.setMemoryBytes(p.getMemoryBytes());
                    snapshot.setMemoryPercent(p.getMemoryPercent());
                    snapshot.setState(p.getState());
                    snapshot.setStartTime(p.getStartTime());
                    snapshot.setPath(p.getPath());
                    snapshot.setUser(p.getUser());
                    snapshot.setThreadCount(p.getThreadCount());
                    snapshot.setSnapshotTime(now);
                    snapshotRepository.save(snapshot);
                    saved++;
                }
            }

            // 清理 24 小时前的旧数据
            snapshotRepository.deleteBySnapshotTimeBefore(now.minusHours(24));

            log.debug("数据库进程快照保存: {} 条（共 {} 个活跃进程）", saved, processes.size());
        } catch (Exception e) {
            log.error("进程快照写入数据库失败", e);
        }
    }
}
