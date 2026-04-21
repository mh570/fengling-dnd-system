package com.fengling.remote.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * SSE (Server-Sent Events) 推送服务
 * 用于实时推送DND游戏状态更新到前端
 */
@Slf4j
@Service
public class SseEmitterService {

    // 每个session对应一个SSE发射器列表（支持多客户端）
    private final Map<String, CopyOnWriteArrayList<SseEmitter>> sessionEmitters = new ConcurrentHashMap<>();

    // 默认超时时间：30分钟
    private static final long SSE_TIMEOUT = 30 * 60 * 1000L;

    /**
     * 注册SSE连接
     */
    public SseEmitter subscribe(String sessionId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        sessionEmitters.computeIfAbsent(sessionId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> {
            log.debug("SSE连接完成: sessionId={}", sessionId);
            removeEmitter(sessionId, emitter);
        });

        emitter.onTimeout(() -> {
            log.debug("SSE连接超时: sessionId={}", sessionId);
            removeEmitter(sessionId, emitter);
        });

        emitter.onError(e -> {
            log.debug("SSE连接错误: sessionId={}, error={}", sessionId, e.getMessage());
            removeEmitter(sessionId, emitter);
        });

        // 发送初始连接成功事件
        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"type\":\"CONNECTED\",\"message\":\"SSE连接成功\"}"));
        } catch (IOException e) {
            log.warn("发送SSE初始事件失败: {}", e.getMessage());
        }

        log.info("新SSE连接注册: sessionId={}, 当前连接数={}", sessionId, getConnectionCount(sessionId));

        return emitter;
    }

    /**
     * 移除发射器
     */
    private void removeEmitter(String sessionId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> emitters = sessionEmitters.get(sessionId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) {
                sessionEmitters.remove(sessionId);
            }
        }
    }

    /**
     * 获取指定session的连接数
     */
    public int getConnectionCount(String sessionId) {
        CopyOnWriteArrayList<SseEmitter> emitters = sessionEmitters.get(sessionId);
        return emitters != null ? emitters.size() : 0;
    }

    /**
     * 广播事件到指定session的所有客户端
     */
    public void broadcast(String sessionId, String eventType, Object data) {
        CopyOnWriteArrayList<SseEmitter> emitters = sessionEmitters.get(sessionId);
        if (emitters == null || emitters.isEmpty()) {
            log.debug("无SSE连接，跳过广播: sessionId={}, eventType={}", sessionId, eventType);
            return;
        }

        String jsonData = convertToJson(data);
        int successCount = 0;

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventType)
                        .data(jsonData));
                successCount++;
            } catch (IOException e) {
                log.debug("SSE发送失败，移除连接: {}", e.getMessage());
                removeEmitter(sessionId, emitter);
            }
        }

        log.debug("SSE广播完成: sessionId={}, eventType={}, 成功={}, 总数={}",
                sessionId, eventType, successCount, emitters.size());
    }

    // ==================== 便捷的广播方法 ====================

    /**
     * 发送属性更新事件
     */
    public void sendAttributeUpdate(String sessionId, String characterId, Map<String, Object> attributes) {
        Map<String, Object> event = Map.of(
                "type", "ATTRIBUTE_UPDATE",
                "characterId", characterId,
                "attributes", attributes
        );
        broadcast(sessionId, "ATTRIBUTE_UPDATE", event);
    }

    /**
     * 发送HP更新事件
     */
    public void sendHpUpdate(String sessionId, String characterId, String characterName, int currentHp, int maxHp, int delta) {
        Map<String, Object> event = Map.of(
                "type", "HP_UPDATE",
                "characterId", characterId,
                "characterName", characterName,
                "currentHp", currentHp,
                "maxHp", maxHp,
                "delta", delta
        );
        broadcast(sessionId, "HP_UPDATE", event);
    }

    /**
     * 发送物品变化事件
     */
    public void sendItemUpdate(String sessionId, String characterId, String characterName, String action, String itemName, int quantity) {
        Map<String, Object> event = Map.of(
                "type", "ITEM_UPDATE",
                "characterId", characterId,
                "characterName", characterName,
                "action", action,  // GAIN, REMOVE, UPDATE
                "itemName", itemName,
                "quantity", quantity
        );
        broadcast(sessionId, "ITEM_UPDATE", event);
    }

    /**
     * 发送状态效果更新事件
     */
    public void sendConditionUpdate(String sessionId, String characterId, String characterName, String action, String conditionType, String description) {
        Map<String, Object> event = Map.of(
                "type", "CONDITION_UPDATE",
                "characterId", characterId,
                "characterName", characterName,
                "action", action,  // APPLY, REMOVE
                "conditionType", conditionType,
                "description", description
        );
        broadcast(sessionId, "CONDITION_UPDATE", event);
    }

    /**
     * 发送印象值更新事件
     */
    public void sendImpressionUpdate(String sessionId, String characterId, String characterName, int delta, int newValue, String reason) {
        Map<String, Object> event = Map.of(
                "type", "IMPRESSION_UPDATE",
                "characterId", characterId,
                "characterName", characterName,
                "delta", delta,
                "newValue", newValue,
                "reason", reason
        );
        broadcast(sessionId, "IMPRESSION_UPDATE", event);
    }

    /**
     * 发送经验值更新事件
     */
    public void sendXpUpdate(String sessionId, String characterId, String characterName, int delta, int newValue, int level) {
        Map<String, Object> event = Map.of(
                "type", "XP_UPDATE",
                "characterId", characterId,
                "characterName", characterName,
                "delta", delta,
                "newValue", newValue,
                "level", level
        );
        broadcast(sessionId, "XP_UPDATE", event);
    }

    /**
     * 发送金币更新事件
     */
    public void sendGoldUpdate(String sessionId, String characterId, String characterName, int delta, int newValue) {
        Map<String, Object> event = Map.of(
                "type", "GOLD_UPDATE",
                "characterId", characterId,
                "characterName", characterName,
                "delta", delta,
                "newValue", newValue
        );
        broadcast(sessionId, "GOLD_UPDATE", event);
    }

    /**
     * 发送骰子结果事件
     */
    public void sendDiceResult(String sessionId, Map<String, Object> rollResult) {
        Map<String, Object> event = Map.of(
                "type", "DICE_RESULT",
                "data", rollResult
        );
        broadcast(sessionId, "DICE_RESULT", event);
    }

    /**
     * 发送同步结果汇总事件
     */
    public void sendSyncResult(String sessionId, Object syncResult) {
        Map<String, Object> event = Map.of(
                "type", "SYNC_RESULT",
                "data", syncResult
        );
        broadcast(sessionId, "SYNC_RESULT", event);
    }

    /**
     * 发送角色创建事件
     */
    public void sendCharacterCreate(String sessionId, String characterId, String characterName, Map<String, Object> characterData) {
        Map<String, Object> event = Map.of(
                "type", "CHARACTER_CREATE",
                "characterId", characterId,
                "characterName", characterName,
                "data", characterData
        );
        broadcast(sessionId, "CHARACTER_CREATE", event);
    }

    /**
     * 发送告白结果事件
     */
    public void sendConfessionResult(String sessionId, boolean success, String message, Long cooldownEnd, Integer rejectionCount) {
        Map<String, Object> event = new ConcurrentHashMap<>();
        event.put("type", "CONFESSION_RESULT");
        event.put("success", success);
        event.put("message", message);
        if (cooldownEnd != null) event.put("cooldownEnd", cooldownEnd);
        if (rejectionCount != null) event.put("rejectionCount", rejectionCount);

        broadcast(sessionId, "CONFESSION_RESULT", event);
    }

    /**
     * 将对象转换为JSON字符串
     */
    private String convertToJson(Object data) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.writeValueAsString(data);
        } catch (Exception e) {
            log.warn("JSON转换失败: {}", e.getMessage());
            return "{\"error\":\"JSON conversion failed\"}";
        }
    }
}
