package com.fengling.remote.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE会话管理器
 * 管理所有活跃的DND冒险页面SSE连接，用于推送状态变化等系统通知
 */
@Slf4j
@Service
public class SseSessionManager {

    // sessionId -> emitter 映射
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /**
     * 注册SSE连接
     */
    public SseEmitter register(String sessionId) {
        // 移除旧连接
        SseEmitter oldEmitter = emitters.remove(sessionId);
        if (oldEmitter != null) {
            try {
                oldEmitter.send(SseEmitter.event().name("close"));
                oldEmitter.complete();
            } catch (Exception e) {
                // ignore
            }
        }

        SseEmitter emitter = new SseEmitter(300000L); // 5分钟超时
        emitters.put(sessionId, emitter);

        emitter.onCompletion(() -> {
            emitters.remove(sessionId);
            log.debug("SSE连接完成: sessionId={}", sessionId);
        });

        emitter.onTimeout(() -> {
            emitters.remove(sessionId);
            log.debug("SSE连接超时: sessionId={}", sessionId);
        });

        emitter.onError(e -> {
            emitters.remove(sessionId);
            log.debug("SSE连接错误: sessionId={}, error={}", sessionId, e.getMessage());
        });

        log.info("SSE连接已注册: sessionId={}, 当前连接数={}", sessionId, emitters.size());
        return emitter;
    }

    /**
     * 注销SSE连接
     */
    public void unregister(String sessionId) {
        SseEmitter emitter = emitters.remove(sessionId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event().name("close"));
                emitter.complete();
            } catch (Exception e) {
                // ignore
            }
        }
        log.info("SSE连接已注销: sessionId={}, 当前连接数={}", sessionId, emitters.size());
    }

    /**
     * 发送系统通知到指定会话
     * @return 是否发送成功
     */
    public boolean sendSystemNotification(String sessionId, String content) {
        SseEmitter emitter = emitters.get(sessionId);
        if (emitter == null) {
            log.debug("会话无活跃SSE连接: sessionId={}", sessionId);
            return false;
        }

        try {
            String data = "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(content) + "\"}";
            emitter.send(SseEmitter.event().data(data));
            log.debug("系统通知已发送: sessionId={}, content={}", sessionId, content);
            return true;
        } catch (IOException e) {
            log.warn("发送系统通知失败，将移除连接: sessionId={}", sessionId);
            emitters.remove(sessionId);
            return false;
        }
    }

    /**
     * 发送状态变化通知
     */
    public boolean sendConditionNotification(String sessionId, String characterName, String action, 
                                            String conditionType, String description) {
        String condName = getConditionName(conditionType);
        String content;
        if ("APPLY".equals(action)) {
            content = "【" + characterName + "】获得了「" + condName + "」状态！" 
                    + (description != null && !description.isBlank() ? " " + description : "");
        } else if ("REMOVE".equals(action)) {
            content = "【" + characterName + "】解除了「" + condName + "」状态！";
        } else {
            content = "【" + characterName + "】状态变化：" + condName;
        }
        return sendSystemNotification(sessionId, content);
    }

    private String getConditionName(String type) {
        if (type == null) return "未知状态";
        try {
            return com.fengling.remote.entity.DndCondition.Types.getName(type);
        } catch (Exception e) {
            return type;
        }
    }

    /**
     * 广播系统通知到所有会话
     */
    public void broadcastSystemNotification(String content) {
        for (String sessionId : emitters.keySet()) {
            sendSystemNotification(sessionId, content);
        }
    }

    /**
     * 检查会话是否有活跃连接
     */
    public boolean hasConnection(String sessionId) {
        return emitters.containsKey(sessionId);
    }

    /**
     * 获取活跃连接数
     */
    public int getConnectionCount() {
        return emitters.size();
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
