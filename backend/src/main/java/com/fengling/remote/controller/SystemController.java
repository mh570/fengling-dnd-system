package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.CpuUsageRecord;
import com.fengling.remote.entity.ProcessInfo;
import com.fengling.remote.entity.AppSystemInfo;
import com.fengling.remote.service.CpuHistoryService;
import com.fengling.remote.service.SystemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 系统管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;
    private final CpuHistoryService cpuHistoryService;

    /** 存活的所有 SSE 连接 */
    private final CopyOnWriteArrayList<SseEmitter> sseEmitters = new CopyOnWriteArrayList<>();

    /** 用于定时推送的线程池 */
    private final ExecutorService sseExecutor = Executors.newCachedThreadPool();

    /**
     * SSE 实时推送进程数据
     * 每 2 秒推送一次最新进程列表
     */
    @GetMapping(value = "/processes/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamProcesses() {
        // 超时 30 分钟，客户端断开自动清理
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        sseEmitters.add(emitter);

        log.info("SSE 客户端连接，当前连接数: {}", sseEmitters.size());

        // 完成/超时/错误时移除
        emitter.onCompletion(() -> { sseEmitters.remove(emitter); log.info("SSE 完成，剩余: {}", sseEmitters.size()); });
        emitter.onTimeout(() -> { sseEmitters.remove(emitter); log.info("SSE 超时，剩余: {}", sseEmitters.size()); });
        emitter.onError(e -> { sseEmitters.remove(emitter); log.info("SSE 错误，剩余: {}", sseEmitters.size()); });

        // 立即发送一次
        sendProcessUpdate(emitter);

        // 定时推送
        sseExecutor.submit(() -> {
            try {
                while (true) {
                    TimeUnit.SECONDS.sleep(2);
                    sendProcessUpdate(emitter);
                }
            } catch (Exception e) {
                // 连接已关闭或异常，忽略
            }
        });

        return emitter;
    }

    private void sendProcessUpdate(SseEmitter emitter) {
        try {
            List<ProcessInfo> processes = systemService.getProcessList(null, null);
            long totalMem = systemService.getTotalMemory();
            emitter.send(SseEmitter.event()
                    .name("processes")
                    .data(processes));
            // 额外发送汇总信息
            emitter.send(SseEmitter.event()
                    .name("summary")
                    .data(Map.of(
                            "totalProcesses", processes.size(),
                            "totalMemory", totalMem,
                            "timestamp", System.currentTimeMillis()
                    )));
        } catch (IOException e) {
            sseEmitters.remove(emitter);
        }
    }

    /**
     * 获取系统资源信息
     */
    @GetMapping("/info")
    public ApiResponse<AppSystemInfo> getSystemInfo() {
        try {
            return ApiResponse.success(systemService.getSystemInfo());
        } catch (Exception e) {
            log.error("获取系统信息失败", e);
            return ApiResponse.error("获取系统信息失败: " + e.getMessage());
        }
    }

    /**
     * 获取 CPU 使用率历史记录
     * @param limit 最多返回的条数（默认 120 条）
     */
    @GetMapping("/cpu-history")
    public ApiResponse<List<CpuUsageRecord>> getCpuHistory(
            @RequestParam(required = false, defaultValue = "120") int limit) {
        try {
            return ApiResponse.success(cpuHistoryService.getRecentHistory(Math.min(limit, 8640)));
        } catch (Exception e) {
            log.error("获取 CPU 历史记录失败", e);
            return ApiResponse.error("获取 CPU 历史记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取进程列表
     *
     * @param sortBy  排序字段: cpu(默认), memory, pid, name
     * @param keyword 名称关键字过滤
     */
    @GetMapping("/processes")
    public ApiResponse<List<ProcessInfo>> getProcesses(
            @RequestParam(required = false, defaultValue = "cpu") String sortBy,
            @RequestParam(required = false) String keyword) {
        try {
            return ApiResponse.success(systemService.getProcessList(sortBy, keyword));
        } catch (Exception e) {
            log.error("获取进程列表失败", e);
            return ApiResponse.error("获取进程列表失败: " + e.getMessage());
        }
    }

    /**
     * 结束进程
     */
    @DeleteMapping("/processes/{pid}")
    public ApiResponse<Boolean> killProcess(@PathVariable int pid) {
        try {
            boolean result = systemService.killProcess(pid);
            if (result) {
                return ApiResponse.success("进程已结束", true);
            } else {
                return ApiResponse.error("结束进程失败，可能权限不足");
            }
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("结束进程失败: pid={}", pid, e);
            return ApiResponse.error("结束进程失败: " + e.getMessage());
        }
    }
}
