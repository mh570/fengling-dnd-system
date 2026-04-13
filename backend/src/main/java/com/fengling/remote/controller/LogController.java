package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.SysLog;
import com.fengling.remote.service.SysLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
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
 * 系统日志控制器
 * - GET /api/logs/stream : SSE 实时推送
 * - GET /api/logs/recent : 获取最近日志
 * - GET /api/logs        : 分页查询
 * - POST /api/logs       : 添加日志
 * - DELETE /api/logs     : 清空日志
 */
@Slf4j
@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class LogController {

    private final SysLogService sysLogService;

    /** SSE 连接列表 */
    private final CopyOnWriteArrayList<SseEmitter> logEmitters = new CopyOnWriteArrayList<>();
    private final ExecutorService logExecutor = Executors.newCachedThreadPool();

    /**
     * SSE 实时推送日志
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamLogs() {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        logEmitters.add(emitter);

        log.info("日志 SSE 客户端连接，当前: {}", logEmitters.size());

        emitter.onCompletion(() -> { logEmitters.remove(emitter); });
        emitter.onTimeout(() -> { logEmitters.remove(emitter); });
        emitter.onError(e -> { logEmitters.remove(emitter); });

        // 立即发送最近日志
        try {
            List<SysLog> recent = sysLogService.getRecentLogs();
            emitter.send(SseEmitter.event().name("init").data(recent));
        } catch (IOException e) {
            logEmitters.remove(emitter);
        }

        // 心跳保持连接
        logExecutor.submit(() -> {
            try {
                while (true) {
                    TimeUnit.SECONDS.sleep(15);
                    try {
                        emitter.send(SseEmitter.event().name("heartbeat").data("ping"));
                    } catch (IOException e) {
                        break;
                    }
                }
            } catch (InterruptedException ignored) {}
        });

        return emitter;
    }

    /**
     * 广播日志到所有 SSE 客户端
     */
    public void broadcastLog(SysLog sysLog) {
        for (SseEmitter emitter : logEmitters) {
            try {
                emitter.send(SseEmitter.event().name("log").data(sysLog));
            } catch (IOException e) {
                logEmitters.remove(emitter);
            }
        }
    }

    /**
     * 获取最近日志
     */
    @GetMapping("/recent")
    public ApiResponse<List<SysLog>> getRecentLogs() {
        return ApiResponse.success(sysLogService.getRecentLogs());
    }

    /**
     * 分页查询日志
     */
    @GetMapping
    public ApiResponse<Page<SysLog>> getLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String module) {
        return ApiResponse.success(sysLogService.getLogs(level, module, page, size));
    }

    /**
     * 获取日志统计
     */
    @GetMapping("/stats")
    public ApiResponse<List<Object[]>> getStats() {
        return ApiResponse.success(sysLogService.getStats());
    }

    /**
     * 前端提交日志（前端各模块通过此接口写入后端日志）
     */
    @PostMapping
    public ApiResponse<Void> addLog(@RequestBody Map<String, String> body) {
        String level = body.getOrDefault("level", "INFO");
        String module = body.getOrDefault("module", "前端");
        String message = body.getOrDefault("message", "");
        String detail = body.get("detail");

        sysLogService.addLog(level, module, message, detail);

        // 广播给所有 SSE 客户端
        SysLog sysLog = new SysLog();
        sysLog.setLevel(level.toUpperCase());
        sysLog.setModule(module);
        sysLog.setMessage(message);
        sysLog.setDetail(detail);
        broadcastLog(sysLog);

        return ApiResponse.success("日志已记录", null);
    }

    /**
     * 清空日志（仅清理数据库，Redis 也会自然过期）
     */
    @DeleteMapping
    public ApiResponse<Void> clearLogs() {
        // 通过删除旧数据来清空
        sysLogService.cleanAllLogs();
        log.info("日志已被清空");
        return ApiResponse.success("日志已清空", null);
    }
}
