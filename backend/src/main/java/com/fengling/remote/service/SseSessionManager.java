package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.HashMap;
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
    
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 事件类型常量
    public static final String EVENT_ATTRIBUTE_UPDATE = "ATTRIBUTE_UPDATE";
    public static final String EVENT_COMBAT_UPDATE = "COMBAT_UPDATE";
    public static final String EVENT_CONDITION_UPDATE = "CONDITION_UPDATE";
    public static final String EVENT_GAME_TIME_UPDATE = "GAME_TIME_UPDATE";
    public static final String EVENT_LOVER_PROPOSAL = "LOVER_PROPOSAL";
    public static final String EVENT_PENDING_ACTION = "PENDING_ACTION";
    public static final String EVENT_MESSAGE_UPDATE = "MESSAGE_UPDATE";
    public static final String EVENT_DICE_RESULT = "DICE_RESULT";

    /**
     * 注册SSE连接
     */
    public SseEmitter register(String sessionId) {
        // 移除旧连接
        SseEmitter oldEmitter = emitters.remove(sessionId);
        if (oldEmitter != null) {
            try {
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
    
    /**
     * 发送结构化事件
     * @param sessionId 会话ID
     * @param eventType 事件类型
     * @param data 事件数据
     * @return 是否发送成功
     */
    public boolean sendEvent(String sessionId, String eventType, Map<String, Object> data) {
        SseEmitter emitter = emitters.get(sessionId);
        if (emitter == null) {
            log.debug("会话无活跃SSE连接: sessionId={}", sessionId);
            return false;
        }
        
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("type", eventType);
            event.put("data", data);
            
            String jsonData = objectMapper.writeValueAsString(event);
            emitter.send(SseEmitter.event().data(jsonData));
            log.debug("SSE事件已发送: sessionId={}, type={}", sessionId, eventType);
            return true;
        } catch (IOException e) {
            log.warn("发送SSE事件失败，将移除连接: sessionId={}, error={}", sessionId, e.getMessage());
            emitters.remove(sessionId);
            return false;
        }
    }
    
    /**
     * 发送属性更新事件
     */
    public boolean sendAttributeUpdate(String sessionId, String characterId, Map<String, Object> attributes) {
        Map<String, Object> data = new HashMap<>();
        data.put("characterId", characterId);
        data.put("attributes", attributes);
        return sendEvent(sessionId, EVENT_ATTRIBUTE_UPDATE, data);
    }
    
    /**
     * 发送战斗更新事件
     */
    public boolean sendCombatUpdate(String sessionId, Map<String, Object> combatData) {
        return sendEvent(sessionId, EVENT_COMBAT_UPDATE, combatData);
    }
    
    /**
     * 发送恋人告白事件
     */
    public boolean sendLoverProposal(String sessionId, String npcId, String npcName, int impression, 
                                     String method, String description) {
        Map<String, Object> data = new HashMap<>();
        data.put("npcId", npcId);
        data.put("npcName", npcName);
        data.put("impression", impression);
        data.put("method", method);
        data.put("description", description);
        return sendEvent(sessionId, EVENT_LOVER_PROPOSAL, data);
    }
    
    /**
     * 发送待处理操作事件
     */
    public boolean sendPendingAction(String sessionId, String actionType, String npcId, String npcName, String description) {
        Map<String, Object> data = new HashMap<>();
        data.put("actionType", actionType);
        data.put("npcId", npcId);
        data.put("npcName", npcName);
        data.put("description", description);
        return sendEvent(sessionId, EVENT_PENDING_ACTION, data);
    }
    
    /**
     * 发送消息更新事件
     */
    public boolean sendMessageUpdate(String sessionId, String senderName, String senderType, 
                                    String roleType, String content, Map<String, Object> gameTime) {
        Map<String, Object> data = new HashMap<>();
        data.put("senderName", senderName);
        data.put("senderType", senderType);
        data.put("roleType", roleType);
        data.put("content", content);
        data.put("gameTime", gameTime);
        return sendEvent(sessionId, EVENT_MESSAGE_UPDATE, data);
    }
    
    /**
     * 发送骰子结果事件
     */
    public boolean sendDiceResult(String sessionId, String type, int roll, int modifier, int total, boolean success) {
        Map<String, Object> data = new HashMap<>();
        data.put("type", type);
        data.put("roll", roll);
        data.put("modifier", modifier);
        data.put("total", total);
        data.put("success", success);
        return sendEvent(sessionId, EVENT_DICE_RESULT, data);
    }
    
    /**
     * 发送游戏时间更新事件
     */
    public boolean sendGameTimeUpdate(String sessionId, Map<String, Object> gameTimeData) {
        return sendEvent(sessionId, EVENT_GAME_TIME_UPDATE, gameTimeData);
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
