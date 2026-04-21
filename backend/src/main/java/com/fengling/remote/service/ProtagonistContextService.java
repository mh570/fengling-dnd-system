package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.ProtagonistContext;
import com.fengling.remote.repository.DndCharacterRepository;
import com.fengling.remote.repository.ProtagonistContextRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 主角上下文服务
 *
 * 功能：
 * 1. 管理每个冒险会话的主角信息
 * 2. 提供主角信息注入到AI Prompt
 * 3. 维护主角与伙伴的关系网络
 * 4. 缓存主角状态提升性能
 *
 * @author 凌
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProtagonistContextService {

    private final ProtagonistContextRepository contextRepository;
    private final DndCharacterRepository characterRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    // Redis缓存前缀
    private static final String PROTAGONIST_CACHE_PREFIX = "protagonist:";
    private static final int CACHE_EXPIRE_MINUTES = 30;

    /**
     * 创建或获取主角上下文
     *
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param characterId 角色ID
     * @return 主角上下文
     */
    @Transactional
    public ProtagonistContext getOrCreateProtagonistContext(String sessionId, String userId, String characterId) {
        // 尝试从缓存获取
        String cacheKey = PROTAGONIST_CACHE_PREFIX + sessionId;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, ProtagonistContext.class);
            } catch (Exception e) {
                log.warn("解析主角上下文缓存失败: {}", e.getMessage());
            }
        }

        // 从数据库查询
        Optional<ProtagonistContext> existing = contextRepository.findBySessionIdAndUserId(sessionId, userId);
        if (existing.isPresent()) {
            // 更新缓存
            cacheProtagonist(existing.get());
            return existing.get();
        }

        // 创建新的主角上下文
        DndCharacter character = characterRepository.findByCharacterId(characterId).orElse(null);
        if (character == null) {
            log.error("主角角色不存在: {}", characterId);
            throw new IllegalArgumentException("角色不存在: " + characterId);
        }

        ProtagonistContext context = ProtagonistContext.builder()
                .sessionId(sessionId)
                .userId(userId)
                .characterId(characterId)
                .characterName(character.getName())
                .race(character.getRace())
                .characterClass(character.getCharacterClass())
                .level(character.getLevel())
                .appearance(character.getOverallAppearance())
                .personalityTags(character.getPersonalityTags())
                .currentHp(character.getCurrentHp() != null ? character.getCurrentHp() : character.getMaxHp())
                .maxHp(character.getMaxHp())
                .gold(character.getGold() != null ? character.getGold() : 0L)
                .notableItems("[]")
                .conditions("[]")
                .build();

        context = contextRepository.save(context);
        cacheProtagonist(context);

        log.info("创建主角上下文: session={}, character={}", sessionId, characterId);
        return context;
    }

    /**
     * 更新主角HP
     */
    @Transactional
    public void updateHp(String sessionId, int currentHp) {
        updateProtagonist(sessionId, context -> {
            context.setCurrentHp(currentHp);
            // 同步到角色表
            if (context.getCharacterId() != null) {
                characterRepository.findByCharacterId(context.getCharacterId())
                        .ifPresent(dndChar -> {
                            dndChar.setCurrentHp(currentHp);
                            characterRepository.save(dndChar);
                        });
            }
        });
    }

    /**
     * 更新主角金币
     */
    @Transactional
    public void updateGold(String sessionId, long gold) {
        updateProtagonist(sessionId, context -> {
            context.setGold(gold);
            // 同步到角色表
            if (context.getCharacterId() != null) {
                characterRepository.findByCharacterId(context.getCharacterId())
                        .ifPresent(dndChar -> {
                            dndChar.setGold(gold);
                            characterRepository.save(dndChar);
                        });
            }
        });
    }

    /**
     * 更新主角状态效果
     */
    @Transactional
    public void updateConditions(String sessionId, List<String> conditions) {
        try {
            final String conditionsJson = objectMapper.writeValueAsString(conditions);
            updateProtagonist(sessionId, context -> context.setConditions(conditionsJson));
        } catch (JsonProcessingException e) {
            log.error("序列化状态效果失败", e);
        }
    }

    /**
     * 添加重要物品
     */
    @Transactional
    public void addNotableItem(String sessionId, String itemName) {
        try {
            ProtagonistContext context = getContextBySessionId(sessionId);
            if (context == null) return;

            List<String> items = new ArrayList<>();
            if (context.getNotableItems() != null && !context.getNotableItems().isBlank()) {
                items = objectMapper.readValue(context.getNotableItems(), new TypeReference<>() {});
            }
            if (!items.contains(itemName)) {
                items.add(itemName);
                context.setNotableItems(objectMapper.writeValueAsString(items));
                contextRepository.save(context);
                cacheProtagonist(context);
            }
        } catch (Exception e) {
            log.error("添加物品失败", e);
        }
    }

    /**
     * 获取主角上下文
     */
    public ProtagonistContext getContextBySessionId(String sessionId) {
        String cacheKey = PROTAGONIST_CACHE_PREFIX + sessionId;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, ProtagonistContext.class);
            } catch (Exception e) {
                log.warn("解析缓存失败", e);
            }
        }

        Optional<ProtagonistContext> contextOpt = contextRepository.findBySessionId(sessionId);
        if (contextOpt.isPresent()) {
            cacheProtagonist(contextOpt.get());
            return contextOpt.get();
        }
        return null;
    }

    /**
     * 删除会话的主角上下文
     */
    @Transactional
    public void deleteBySessionId(String sessionId) {
        contextRepository.deleteBySessionId(sessionId);
        redisTemplate.delete(PROTAGONIST_CACHE_PREFIX + sessionId);
        log.info("删除主角上下文: session={}", sessionId);
    }

    /**
     * 生成主角信息Prompt片段
     */
    public String buildProtagonistPrompt(String sessionId) {
        ProtagonistContext context = getContextBySessionId(sessionId);
        if (context == null) return "";

        StringBuilder sb = new StringBuilder();
        sb.append("[PROTAGONIST_INFO]\n");
        sb.append("The player's character:\n");
        sb.append("Name: ").append(context.getCharacterName()).append("\n");

        if (context.getRace() != null) {
            sb.append("Race: ").append(context.getRace());
        }
        if (context.getCharacterClass() != null) {
            sb.append(" | Class: ").append(context.getCharacterClass());
        }
        if (context.getLevel() != null) {
            sb.append(" | Level: ").append(context.getLevel());
        }
        sb.append("\n");

        if (context.getAppearance() != null) {
            sb.append("Appearance: ").append(context.getAppearance()).append("\n");
        }

        if (context.getPersonalityTags() != null) {
            sb.append("Personality: ").append(context.getPersonalityTags()).append("\n");
        }

        if (context.getCurrentHp() != null && context.getMaxHp() != null) {
            sb.append("Current HP: ").append(context.getCurrentHp())
              .append("/").append(context.getMaxHp()).append("\n");
        }

        if (context.getConditions() != null && !context.getConditions().isBlank()) {
            try {
                List<String> conditions = objectMapper.readValue(context.getConditions(), new TypeReference<>() {});
                if (!conditions.isEmpty()) {
                    sb.append("Conditions: ").append(String.join(", ", conditions)).append("\n");
                }
            } catch (Exception e) {
                // 忽略
            }
        }

        if (context.getGold() != null) {
            sb.append("Gold: ").append(context.getGold()).append("\n");
        }

        sb.append("\nAddress the player as \"冒险者\" or by their character's name.\n\n");
        return sb.toString();
    }

    // ==================== 私有方法 ====================

    private void updateProtagonist(String sessionId, java.util.function.Consumer<ProtagonistContext> updater) {
        ProtagonistContext context = contextRepository.findBySessionId(sessionId).orElse(null);
        if (context == null) {
            log.warn("未找到主角上下文: {}", sessionId);
            return;
        }

        updater.accept(context);
        contextRepository.save(context);
        cacheProtagonist(context);
    }

    private void cacheProtagonist(ProtagonistContext context) {
        try {
            String cacheKey = PROTAGONIST_CACHE_PREFIX + context.getSessionId();
            redisTemplate.opsForValue().set(cacheKey,
                    objectMapper.writeValueAsString(context),
                    CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("缓存主角上下文失败", e);
        }
    }
}
