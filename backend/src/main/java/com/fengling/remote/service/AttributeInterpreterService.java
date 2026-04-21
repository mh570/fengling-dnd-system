package com.fengling.remote.service;

import com.fengling.remote.repository.DndCharacterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 属性解读服务
 * 解析AI返回的指令，更新角色属性
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttributeInterpreterService {

    private final SseSessionManager sseSessionManager;
    private final DndCharacterRepository characterRepository;
    private final ImpressionService impressionService;

    // 指令模式
    private static final Pattern UPDATE_ATTR_PATTERN = Pattern.compile("\\[UPDATE_ATTRIBUTE\\]\\s*\\{([^}]+)\\}");
    private static final Pattern IMPRESSION_PATTERN = Pattern.compile("\\[IMPRESSION_CHANGE\\]\\s*(\\w+):\\s*([+-]?\\d+)");
    private static final Pattern CONDITION_PATTERN = Pattern.compile("\\[CONDITION\\]\\s*(\\w+):\\s*(\\w+)");

    /**
     * 解析AI返回内容中的指令
     */
    public void interpretAiResponse(String sessionId, String content, String characterId) {
        if (content == null || content.isBlank()) return;

        // 解析属性更新指令
        parseAttributeUpdates(sessionId, content, characterId);

        // 解析印象值变化
        parseImpressionChanges(sessionId, content);

        // 解析状态效果
        parseConditionChanges(sessionId, content);

        // 解析恋人告白
        parseLoverProposal(sessionId, content);

        // 解析待处理操作
        parsePendingActions(sessionId, content);
    }

    /**
     * 解析 [UPDATE_ATTRIBUTE] {key: value} 格式的指令
     */
    private void parseAttributeUpdates(String sessionId, String content, String characterId) {
        Matcher matcher = UPDATE_ATTR_PATTERN.matcher(content);
        while (matcher.find()) {
            String attrsStr = matcher.group(1);
            Map<String, Object> updates = parseAttributes(attrsStr);

            if (!updates.isEmpty() && characterId != null) {
                // 更新角色属性
                var character = characterRepository.findByCharacterId(characterId);
                if (character.isPresent()) {
                    var charEntity = character.get();
                    applyUpdates(charEntity, updates);
                    characterRepository.save(charEntity);

                    // 发送SSE事件
                    sseSessionManager.sendAttributeUpdate(sessionId, characterId, updates);
                    log.info("属性更新: characterId={}, updates={}", characterId, updates);
                }
            }
        }
    }

    /**
     * 解析 [IMPRESSION_CHANGE] npcId: +-value 格式的指令
     */
    private void parseImpressionChanges(String sessionId, String content) {
        Matcher matcher = IMPRESSION_PATTERN.matcher(content);
        while (matcher.find()) {
            String npcId = matcher.group(1);
            int change = Integer.parseInt(matcher.group(2));

            // 更新印象值
            impressionService.modifyImpression(npcId, change);

            // 获取更新后的值
            int newValue = impressionService.getImpression(npcId);

            // 发送SSE事件
            Map<String, Object> update = new HashMap<>();
            update.put("impression", newValue);
            sseSessionManager.sendAttributeUpdate(sessionId, npcId, update);

            log.info("印象值变化: npcId={}, change={}, newValue={}", npcId, change, newValue);
        }
    }

    /**
     * 解析 [CONDITION] character: conditionType 格式的指令
     */
    private void parseConditionChanges(String sessionId, String content) {
        Matcher matcher = CONDITION_PATTERN.matcher(content);
        while (matcher.find()) {
            String characterName = matcher.group(1);
            String conditionType = matcher.group(2);

            // 这里可以调用ConditionService添加状态
            // sseSessionManager.sendConditionNotification(sessionId, characterName, "APPLY", conditionType, null);
            log.info("状态效果: character={}, condition={}", characterName, conditionType);
        }
    }

    /**
     * 解析恋人告白指令
     */
    private void parseLoverProposal(String sessionId, String content) {
        // 检查是否包含告白触发词
        if (content.contains("[LOVER_PROPOSAL]")) {
            // 解析NPC信息和印象值
            String npcName = extractValue(content, "npcName");
            String npcId = extractValue(content, "npcId");
            int impression = extractIntValue(content, "impression");
            String method = extractValue(content, "method");
            String description = extractValue(content, "description");

            if (npcId != null && npcName != null) {
                sseSessionManager.sendLoverProposal(sessionId, npcId, npcName, impression,
                        method != null ? method : "CONFESSION",
                        description != null ? description : "向你表达了心意");
            }
        }
    }

    /**
     * 解析待处理操作指令
     */
    private void parsePendingActions(String sessionId, String content) {
        // 检查各种待处理操作
        if (content.contains("[PENDING_PROPOSAL]")) {
            String npcName = extractValue(content, "npcName");
            String npcId = extractValue(content, "npcId");
            String description = extractValue(content, "description");
            sseSessionManager.sendPendingAction(sessionId, "PROPOSAL", npcId, npcName,
                    description != null ? description : "向你提出了请求");
        }

        if (content.contains("[PENDING_DEAL]")) {
            String npcName = extractValue(content, "npcName");
            String npcId = extractValue(content, "npcId");
            String description = extractValue(content, "description");
            sseSessionManager.sendPendingAction(sessionId, "DEAL", npcId, npcName,
                    description != null ? description : "向你提出了交易");
        }

        if (content.contains("[PENDING_SURRENDER]")) {
            String npcName = extractValue(content, "npcName");
            String npcId = extractValue(content, "npcId");
            String description = extractValue(content, "description");
            sseSessionManager.sendPendingAction(sessionId, "SURRENDER", npcId, npcName,
                    description != null ? description : "向你投降");
        }
    }

    /**
     * 解析属性字符串
     */
    private Map<String, Object> parseAttributes(String attrsStr) {
        Map<String, Object> result = new HashMap<>();

        // 解析 key: value 格式
        Pattern pairPattern = Pattern.compile("(\\w+):\\s*([+-]?\\d+(?:\\.\\d+)?)");
        Matcher pairMatcher = pairPattern.matcher(attrsStr);

        while (pairMatcher.find()) {
            String key = pairMatcher.group(1);
            String value = pairMatcher.group(2);

            // 尝试解析为数字
            try {
                if (value.contains(".")) {
                    result.put(key, Double.parseDouble(value));
                } else {
                    result.put(key, Integer.parseInt(value));
                }
            } catch (NumberFormatException e) {
                // 如果不是数字，保留为字符串
                result.put(key, value);
            }
        }

        return result;
    }

    /**
     * 应用属性更新到角色实体
     */
    private void applyUpdates(Object entity, Map<String, Object> updates) {
        // 使用反射或MapStruct等方式应用更新
        // 这里简化为直接使用实体类字段
        // 具体实现取决于DndCharacter实体结构
    }

    /**
     * 提取字符串值
     */
    private String extractValue(String content, String key) {
        Pattern pattern = Pattern.compile(key + ":\\s*([^,\\]]+)");
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * 提取整数值
     */
    private int extractIntValue(String content, String key) {
        Pattern pattern = Pattern.compile(key + ":\\s*([+-]?\\d+)");
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }
}
