package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fengling.remote.entity.CpuUsageRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 系统资源历史记录服务
 * - 每 10 秒采样一次，存储在 Redis
 * - 保留最近 24 小时数据
 * - 记录 CPU/内存/GPU/磁盘/网络速率
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CpuHistoryService implements CommandLineRunner {

    private final SystemService systemService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CPU_HISTORY_KEY = "system:cpu:history";
    private static final int MAX_RECORDS = 8640; // 24h * 3600s / 10s = 8640 条
    private static final int SAMPLE_INTERVAL_SECONDS = 10;

    private final Thread samplerThread = new Thread(this::samplingLoop, "system-sampler");
    private volatile boolean running = true;

    // 上一轮网络字节数（用于计算速率）
    private volatile long prevNetworkSent = 0;
    private volatile long prevNetworkRecv = 0;

    @Override
    public void run(String... args) {
        if (!objectMapper.findModules().stream().anyMatch(m -> m.getModuleName().equals("jackson-datatype-jsr310"))) {
            objectMapper.registerModule(new JavaTimeModule());
        }
        samplerThread.setDaemon(true);
        samplerThread.start();
        log.info("系统资源采样线程已启动，间隔 {} 秒", SAMPLE_INTERVAL_SECONDS);
    }

    private void samplingLoop() {
        // 先采样一次以初始化网络基准值
        try {
            Thread.sleep(2000);
            com.fengling.remote.entity.AppSystemInfo info = systemService.getSystemInfo();
            prevNetworkSent = info.getNetworkBytesSent();
            prevNetworkRecv = info.getNetworkBytesRecv();
        } catch (Exception ignored) {}

        while (running) {
            try {
                Thread.sleep(SAMPLE_INTERVAL_SECONDS * 1000);
                recordSystemUsage();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.warn("系统采样异常: {}", e.getMessage());
            }
        }
    }

    /**
     * 记录当前所有系统资源使用率
     */
    public void recordSystemUsage() {
        try {
            com.fengling.remote.entity.AppSystemInfo info = systemService.getSystemInfo();

            // 计算网络速率（Bytes/s）
            double sentRate = 0;
            double recvRate = 0;
            if (prevNetworkSent > 0 || prevNetworkRecv > 0) {
                long deltaSent = Math.max(0, info.getNetworkBytesSent() - prevNetworkSent);
                long deltaRecv = Math.max(0, info.getNetworkBytesRecv() - prevNetworkRecv);
                sentRate = (double) deltaSent / SAMPLE_INTERVAL_SECONDS;
                recvRate = (double) deltaRecv / SAMPLE_INTERVAL_SECONDS;
            }
            prevNetworkSent = info.getNetworkBytesSent();
            prevNetworkRecv = info.getNetworkBytesRecv();

            // 尝试获取 GPU 信息
            GpuInfo gpuInfo = detectGpu();

            CpuUsageRecord record = CpuUsageRecord.builder()
                    .timestamp(LocalDateTime.now())
                    .cpuUsage(info.getCpuUsage())
                    .memoryUsage(info.getMemoryUsage())
                    .memoryUsed(info.getUsedMemory())
                    .memoryTotal(info.getTotalMemory())
                    .diskUsage(info.getDiskUsage())
                    .diskUsed(info.getUsedDisk())
                    .diskTotal(info.getTotalDisk())
                    .networkSentRate(sentRate)
                    .networkRecvRate(recvRate)
                    .build();

            if (gpuInfo != null) {
                record.setGpuUsage(gpuInfo.usage);
                record.setGpuName(gpuInfo.name);
                record.setGpuMemoryUsed(gpuInfo.memoryUsed);
                record.setGpuMemoryTotal(gpuInfo.memoryTotal);
                record.setGpuTemperature(gpuInfo.temperature);
            }

            String json = objectMapper.writeValueAsString(record);
            redisTemplate.opsForList().leftPush(CPU_HISTORY_KEY, json);
            redisTemplate.opsForList().trim(CPU_HISTORY_KEY, 0, MAX_RECORDS - 1);
            redisTemplate.expire(CPU_HISTORY_KEY, 25, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("记录系统资源使用率失败: {}", e.getMessage());
        }
    }

    /**
     * 简易 GPU 检测（Windows: nvidia-smi, Linux: 读取 /sys）
     */
    private GpuInfo detectGpu() {
        try {
            String osName = System.getProperty("os.name", "").toLowerCase();
            if (osName.contains("win")) {
                return detectGpuWindows();
            } else if (osName.contains("linux")) {
                return detectGpuLinux();
            }
        } catch (Exception e) {
            log.debug("GPU 检测失败: {}", e.getMessage());
        }
        return null;
    }

    private GpuInfo detectGpuWindows() throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "cmd", "/c", "nvidia-smi",
                "--query-gpu=name,utilization.gpu,memory.used,memory.total,temperature.gpu",
                "--format=csv,noheader,nounits"
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();
        p.waitFor(5, TimeUnit.SECONDS);
        String output = new String(p.getInputStream().readAllBytes()).trim();
        if (output.isEmpty()) return null;

        String[] parts = output.split(",\\s*");
        if (parts.length < 5) return null;

        return new GpuInfo(
                parts[0].trim(),
                Double.parseDouble(parts[1].trim()),
                Double.parseDouble(parts[2].trim()) * 1024 * 1024,   // MB -> Bytes
                Double.parseDouble(parts[3].trim()) * 1024 * 1024,
                Double.parseDouble(parts[4].trim())
        );
    }

    private GpuInfo detectGpuLinux() throws Exception {
        // 尝试 nvidia-smi
        ProcessBuilder pb = new ProcessBuilder(
                "nvidia-smi",
                "--query-gpu=name,utilization.gpu,memory.used,memory.total,temperature.gpu",
                "--format=csv,noheader,nounits"
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();
        p.waitFor(5, TimeUnit.SECONDS);
        String output = new String(p.getInputStream().readAllBytes()).trim();
        if (output.isEmpty()) return null;

        String[] parts = output.split(",\\s*");
        if (parts.length < 5) return null;

        return new GpuInfo(
                parts[0].trim(),
                Double.parseDouble(parts[1].trim()),
                Double.parseDouble(parts[2].trim()) * 1024 * 1024,
                Double.parseDouble(parts[3].trim()) * 1024 * 1024,
                Double.parseDouble(parts[4].trim())
        );
    }

    private record GpuInfo(String name, double usage, double memoryUsed, double memoryTotal, double temperature) {}

    public List<CpuUsageRecord> getRecentHistory(int limit) {
        try {
            List<String> records = redisTemplate.opsForList().range(CPU_HISTORY_KEY, 0, Math.min(limit, MAX_RECORDS) - 1);
            if (records == null || records.isEmpty()) {
                return Collections.emptyList();
            }
            List<CpuUsageRecord> result = new ArrayList<>();
            for (String json : records) {
                try {
                    result.add(objectMapper.readValue(json, CpuUsageRecord.class));
                } catch (Exception e) {
                    log.debug("解析系统记录失败: {}", json);
                }
            }
            Collections.reverse(result);
            return result;
        } catch (Exception e) {
            log.warn("获取系统历史记录失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<CpuUsageRecord> getHistoryRange(LocalDateTime start, LocalDateTime end) {
        List<CpuUsageRecord> all = getRecentHistory(MAX_RECORDS);
        List<CpuUsageRecord> filtered = new ArrayList<>();
        for (CpuUsageRecord record : all) {
            if (record.getTimestamp() != null
                    && !record.getTimestamp().isBefore(start)
                    && !record.getTimestamp().isAfter(end)) {
                filtered.add(record);
            }
        }
        return filtered;
    }

    public void clearHistory() {
        redisTemplate.delete(CPU_HISTORY_KEY);
        log.info("系统历史记录已清除");
    }

    public long getRecordCount() {
        Long count = redisTemplate.opsForList().size(CPU_HISTORY_KEY);
        return count != null ? count : 0;
    }
}
