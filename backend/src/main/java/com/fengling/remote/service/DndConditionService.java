package com.fengling.remote.service;

import com.fengling.remote.entity.DndCondition;
import com.fengling.remote.repository.DndConditionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DND 条件状态服务
 * 管理角色的各种状态效果
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndConditionService {

    private final DndConditionRepository conditionRepository;

    /**
     * 添加状态效果
     */
    @Transactional
    public DndCondition addCondition(String sessionId, String characterId, String characterName,
                                      String conditionType, String sourceName, String sourceCharacterId,
                                      Integer durationRounds, Integer level, String description) {
        // 检查是否已有该状态
        if (conditionRepository.existsBySessionIdAndCharacterIdAndConditionType(sessionId, characterId, conditionType)) {
            // 如果已存在，更新持续时间
            DndCondition existing = conditionRepository
                    .findBySessionIdAndCharacterIdAndConditionType(sessionId, characterId, conditionType)
                    .orElseThrow();
            existing.setDurationRounds(durationRounds);
            existing.setRemainingRounds(durationRounds);
            existing.setLevel(level);
            existing.setSourceName(sourceName);
            existing.setUpdatedAt(LocalDateTime.now());
            return conditionRepository.save(existing);
        }

        DndCondition condition = DndCondition.builder()
                .sessionId(sessionId)
                .characterId(characterId)
                .characterName(characterName)
                .conditionType(conditionType)
                .conditionName(DndCondition.Types.getName(conditionType))
                .sourceName(sourceName)
                .sourceCharacterId(sourceCharacterId)
                .durationRounds(durationRounds)
                .remainingRounds(durationRounds)
                .level(level)
                .description(description != null ? description : DndCondition.Types.getDescription(conditionType))
                .build();

        return conditionRepository.save(condition);
    }

    /**
     * 移除状态效果
     */
    @Transactional
    public void removeCondition(String sessionId, String characterId, String conditionType) {
        conditionRepository.deleteBySessionIdAndCharacterIdAndConditionType(sessionId, characterId, conditionType);
    }

    /**
     * 移除角色所有状态
     */
    @Transactional
    public void clearAllConditions(String sessionId, String characterId) {
        conditionRepository.deleteAllBySessionIdAndCharacterId(sessionId, characterId);
    }

    /**
     * 清除会话所有状态
     */
    @Transactional
    public void clearSessionConditions(String sessionId) {
        conditionRepository.deleteAllBySessionId(sessionId);
    }

    /**
     * 获取角色状态列表
     */
    public List<DndCondition> getCharacterConditions(String sessionId, String characterId) {
        return conditionRepository.findBySessionIdAndCharacterId(sessionId, characterId);
    }

    /**
     * 获取会话所有状态
     */
    public List<DndCondition> getSessionConditions(String sessionId) {
        return conditionRepository.findBySessionId(sessionId);
    }

    /**
     * 检查角色是否有某状态
     */
    public boolean hasCondition(String sessionId, String characterId, String conditionType) {
        return conditionRepository.existsBySessionIdAndCharacterIdAndConditionType(sessionId, characterId, conditionType);
    }

    /**
     * 回合结束，减少所有状态持续时间
     * 返回被清除的状态列表
     */
    @Transactional
    public List<DndCondition> endRound(String sessionId) {
        // 减少轮数
        conditionRepository.decrementRounds(sessionId);
        // 清除已过期的状态
        conditionRepository.removeExpiredConditions(sessionId);
        // 返回剩余状态
        return conditionRepository.findBySessionId(sessionId);
    }

    /**
     * 批量应用状态（用于战斗开始/结束）
     */
    @Transactional
    public void applyConditions(String sessionId, String characterId, String characterName,
                                List<ApplyConditionRequest> conditions) {
        for (ApplyConditionRequest req : conditions) {
            addCondition(sessionId, characterId, characterName,
                    req.conditionType, req.sourceName, req.sourceCharacterId,
                    req.durationRounds, req.level, req.description);
        }
    }

    /**
     * 移除多个状态
     */
    @Transactional
    public void removeConditions(String sessionId, String characterId, List<String> conditionTypes) {
        for (String type : conditionTypes) {
            conditionRepository.deleteBySessionIdAndCharacterIdAndConditionType(sessionId, characterId, type);
        }
    }

    /**
     * 获取角色状态的效果影响（用于前端显示和AI参考）
     */
    public Map<String, Object> getConditionEffects(String sessionId, String characterId) {
        List<DndCondition> conditions = conditionRepository.findBySessionIdAndCharacterId(sessionId, characterId);
        return getConditionEffectsFromList(conditions, characterId);
    }

    /**
     * 从状态列表计算效果影响
     */
    public Map<String, Object> getConditionEffectsFromList(List<DndCondition> conditions, String characterId) {
        Map<String, Object> effects = new HashMap<>();

        boolean hasAdvantage = false;
        boolean hasDisadvantage = false;
        int acModifier = 0;
        int attackModifier = 0;
        int damageModifier = 0;
        int speedModifier = 0;
        int exhaustionLevel = 0;
        boolean canAct = true;
        boolean canMove = true;
        boolean canAttack = true;
        boolean canConcentrate = true;
        String summary = "";
        List<String> activeConditions = new ArrayList<>();

        for (DndCondition cond : conditions) {
            String type = cond.getConditionType();
            activeConditions.add(type);
            int level = cond.getLevel() != null ? cond.getLevel() : 1;

            switch (type) {
                case DndCondition.Types.PARALYZED, DndCondition.Types.STUNNED,
                     DndCondition.Types.INCAPACITATED, DndCondition.Types.UNCONSCIOUS -> {
                    canAct = false;
                    canMove = false;
                    canAttack = false;
                    canConcentrate = false;
                    acModifier += 2;
                }
                case DndCondition.Types.POISONED -> hasDisadvantage = true;
                case DndCondition.Types.FRIGHTENED -> hasDisadvantage = true;
                case DndCondition.Types.BLINDED -> {
                    hasDisadvantage = true;
                    // BLINDED: 对自己看不到的敌人有劣势
                }
                case DndCondition.Types.RESTRAINED -> {
                    hasDisadvantage = true;
                    acModifier -= 2;
                    canMove = false;
                }
                case DndCondition.Types.HASTED -> {
                    speedModifier += 100;
                }
                case DndCondition.Types.SLOWED -> {
                    speedModifier -= 50;
                }
                case DndCondition.Types.BLESSED, DndCondition.Types.INVISIBLE -> hasAdvantage = true;
                case DndCondition.Types.CURSED -> hasDisadvantage = true;
                case DndCondition.Types.RAGING -> damageModifier += 2;
                default -> {}
            }

            // 力竭效果
            if (type.startsWith("EXHAUSTION")) {
                int lvl = type.length() > 10 ? Integer.parseInt(type.substring(10)) : level;
                exhaustionLevel = Math.max(exhaustionLevel, lvl);
            }
        }

        // 力竭效果叠加
        if (exhaustionLevel >= 1) canMove = false;
        if (exhaustionLevel >= 2) hasDisadvantage = true;
        if (exhaustionLevel >= 4) {
            canAct = false;
        }
        if (exhaustionLevel >= 5) {
            canMove = false;
            speedModifier = -100;
        }

        effects.put("hasAdvantage", hasAdvantage);
        effects.put("hasDisadvantage", hasDisadvantage);
        effects.put("acModifier", acModifier);
        effects.put("attackModifier", attackModifier);
        effects.put("damageModifier", damageModifier);
        effects.put("speedModifier", speedModifier);
        effects.put("canAct", canAct);
        effects.put("canMove", canMove);
        effects.put("canAttack", canAttack);
        effects.put("canConcentrate", canConcentrate);
        effects.put("exhaustionLevel", exhaustionLevel);
        effects.put("activeConditions", activeConditions);
        effects.put("summary", buildConditionSummary(conditions, exhaustionLevel));

        return effects;
    }

    private String buildConditionSummary(List<DndCondition> conditions, int exhaustionLevel) {
        if (conditions.isEmpty()) return "无异常状态";
        List<String> parts = new ArrayList<>();
        for (DndCondition cond : conditions) {
            String name = cond.getConditionName();
            String desc = cond.getDescription() != null && !cond.getDescription().isBlank()
                ? cond.getDescription()
                : DndCondition.Types.getDescription(cond.getConditionType());
            parts.add(name + "：" + (desc.length() > 30 ? desc.substring(0, 30) + "..." : desc));
        }
        if (exhaustionLevel > 0) {
            parts.add("力竭" + exhaustionLevel + "级：" + DndCondition.Types.getExhaustionEffect(exhaustionLevel));
        }
        return String.join("；", parts);
    }

    /**
     * 应用力竭等级（同步更新力竭状态）
     */
    @Transactional
    public void applyExhaustionLevel(String sessionId, String characterId, String characterName, int level) {
        // 先清除所有旧力竭状态
        for (int i = 1; i <= 6; i++) {
            conditionRepository.deleteBySessionIdAndCharacterIdAndConditionType(sessionId, characterId, "EXHAUSTION_" + i);
        }
        if (level > 0 && level <= 6) {
            addCondition(sessionId, characterId, characterName,
                "EXHAUSTION_" + level, "系统", null, -1, level,
                DndCondition.Types.getExhaustionEffect(level));
        }
    }

    /**
     * 获取会话中所有角色及状态摘要（AI用）
     */
    public List<Map<String, Object>> getAllCharactersConditions(String sessionId) {
        List<DndCondition> allConditions = conditionRepository.findBySessionId(sessionId);
        Map<String, List<DndCondition>> byCharacter = new HashMap<>();
        for (DndCondition cond : allConditions) {
            byCharacter.computeIfAbsent(cond.getCharacterId(), k -> new ArrayList<>()).add(cond);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<DndCondition>> entry : byCharacter.entrySet()) {
            List<DndCondition> charsConds = entry.getValue();
            if (!charsConds.isEmpty()) {
                Map<String, Object> info = new HashMap<>();
                info.put("characterId", entry.getKey());
                info.put("characterName", charsConds.get(0).getCharacterName());
                info.put("conditions", charsConds);
                info.put("effects", getConditionEffectsFromList(charsConds, entry.getKey()));
                result.add(info);
            }
        }
        return result;
    }

    /**
     * 应用状态请求
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class ApplyConditionRequest {
        private String conditionType;
        private String sourceName;
        private String sourceCharacterId;
        private Integer durationRounds;
        private Integer level;
        private String description;
    }

    /**
     * 获取角色活跃状态（简化版本，需要sessionId）
     */
    public List<DndCondition> getActiveConditions(String sessionId, String characterId) {
        return conditionRepository.findBySessionIdAndCharacterId(sessionId, characterId);
    }
}
