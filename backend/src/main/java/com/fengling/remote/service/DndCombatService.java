package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.DndCombat;
import com.fengling.remote.entity.DndCondition;
import com.fengling.remote.repository.DndCharacterRepository;
import com.fengling.remote.repository.DndCombatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * DND 战斗流程服务
 * 管理战斗开始、先攻排序、回合轮转、战斗结束
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndCombatService {

    private final DndCombatRepository combatRepository;
    private final DndCharacterRepository characterRepository;
    private final DndConditionService conditionService;
    private final DndRollService rollService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 开始新战斗
     */
    @Transactional
    public DndCombat startCombat(String sessionId, String combatName, String createdBy,
                                  List<String> participantIds, String combatType, String description) {
        // 结束已有的战斗
        combatRepository.endAllCombats(sessionId);
        // 清除所有状态
        conditionService.clearSessionConditions(sessionId);

        // 获取参与者
        List<DndCharacter> participants = characterRepository.findBySessionId(sessionId).stream()
                .filter(c -> participantIds.contains(c.getCharacterId()))
                .collect(Collectors.toList());

        // 计算先攻
        List<DndCombat.InitiativeEntry> initiativeOrder = calculateInitiative(sessionId, participants);

        // 创建战斗
        DndCombat combat = DndCombat.builder()
                .sessionId(sessionId)
                .combatName(combatName)
                .status(DndCombat.Status.ACTIVE)
                .currentRound(1)
                .currentTurnIndex(0)
                .initiativeOrder(toJson(initiativeOrder))
                .combatType(combatType != null ? combatType : "NORMAL")
                .description(description)
                .createdBy(createdBy)
                .startedAt(LocalDateTime.now())
                .build();

        combat = combatRepository.save(combat);

        // 生成战斗开始消息
        StringBuilder msg = new StringBuilder();
        msg.append("=== 战斗开始: ").append(combatName).append(" ===\n\n");
        msg.append("**先攻顺序:**\n");
        for (int i = 0; i < initiativeOrder.size(); i++) {
            DndCombat.InitiativeEntry entry = initiativeOrder.get(i);
            msg.append(String.format("%d. **%s** - 先攻值 %d\n",
                    i + 1, entry.getCharacterName(), entry.getTotalInitiative()));
        }

        return combat;
    }

    /**
     * 计算先攻顺序
     */
    private List<DndCombat.InitiativeEntry> calculateInitiative(String sessionId, List<DndCharacter> characters) {
        List<DndCombat.InitiativeEntry> entries = new ArrayList<>();

        for (DndCharacter ch : characters) {
            // 投掷先攻
            DndRollService.RollResult rollResult = rollService.roll(
                    sessionId, ch.getCharacterId(), ch.getName(),
                    "SYSTEM", "d20", "INITIATIVE", "先攻投掷"
            );

            int roll = rollResult.total;
            int bonus = ch.getInitiativeBonus() != null ? ch.getInitiativeBonus() : 0;
            // DND 5e 先攻规则：敏捷调整值
            int dexMod = (ch.getDexterity() - 10) / 2;
            int total = roll + Math.max(bonus, dexMod);

            entries.add(DndCombat.InitiativeEntry.builder()
                    .characterId(ch.getCharacterId())
                    .characterName(ch.getName())
                    .characterType(ch.getType())
                    .initiativeRoll(roll)
                    .initiative(bonus)
                    .totalInitiative(total)
                    .isActive(false)
                    .hasActed(false)
                    .isDefeated(false)
                    .currentHp(ch.getCurrentHp())
                    .maxHp(ch.getMaxHp())
                    .build());
        }

        // 按总先攻值降序排列
        entries.sort((a, b) -> {
            int cmp = b.getTotalInitiative().compareTo(a.getTotalInitiative());
            if (cmp != 0) return cmp;
            // 平局时按敏捷调整值
            return b.getInitiative().compareTo(a.getInitiative());
        });

        // 标记第一个为当前行动者
        if (!entries.isEmpty()) {
            entries.get(0).setIsActive(true);
        }

        return entries;
    }

    /**
     * 获取当前战斗状态
     */
    public Optional<DndCombat> getActiveCombat(String sessionId) {
        return combatRepository.findActiveBySessionId(sessionId);
    }

    /**
     * 下一回合
     */
    @Transactional
    public DndCombat nextTurn(String sessionId) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));

        List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());
        if (order.isEmpty()) {
            throw new IllegalStateException("没有参与者");
        }

        // 标记当前角色已行动
        int currentIdx = combat.getCurrentTurnIndex();
        order.get(currentIdx).setHasActed(true);
        order.get(currentIdx).setIsActive(false);

        // 移动到下一个
        currentIdx++;
        if (currentIdx >= order.size()) {
            // 新的一轮
            currentIdx = 0;
            combat.setCurrentRound(combat.getCurrentRound() + 1);

            // 重置所有角色的本轮行动状态
            for (DndCombat.InitiativeEntry entry : order) {
                entry.setHasActed(false);
            }

            // 回合结束，减少状态持续时间
            conditionService.endRound(sessionId);
        }

        // 跳过已被击败的
        while (currentIdx < order.size() && order.get(currentIdx).getIsDefeated()) {
            currentIdx++;
        }
        if (currentIdx >= order.size()) {
            currentIdx = 0;
        }

        combat.setCurrentTurnIndex(currentIdx);
        order.get(currentIdx).setIsActive(true);
        combat.setInitiativeOrder(toJson(order));

        return combatRepository.save(combat);
    }

    /**
     * 跳过当前角色
     */
    @Transactional
    public DndCombat skipTurn(String sessionId) {
        return nextTurn(sessionId);
    }

    /**
     * 更新角色HP
     */
    @Transactional
    public DndCombat updateHp(String sessionId, String characterId, int hpChange) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));

        List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());

        for (DndCombat.InitiativeEntry entry : order) {
            if (entry.getCharacterId().equals(characterId)) {
                int newHp = (entry.getCurrentHp() != null ? entry.getCurrentHp() : 0) + hpChange;
                int maxHp = entry.getMaxHp() != null ? entry.getMaxHp() : newHp;

                entry.setCurrentHp(Math.max(0, Math.min(newHp, maxHp)));

                // 更新角色表
                characterRepository.findByCharacterId(characterId).ifPresent(ch -> {
                    ch.setCurrentHp(entry.getCurrentHp());
                    characterRepository.save(ch);
                });

                // 检查是否被击败
                if (entry.getCurrentHp() <= 0) {
                    entry.setIsDefeated(true);
                    // 清除物理状态，保留魔法状态
                    conditionService.addCondition(sessionId, characterId, entry.getCharacterName(),
                            DndCondition.Types.UNCONSCIOUS, "战斗", null, -1, 1, "生命值降至0");
                }

                break;
            }
        }

        combat.setInitiativeOrder(toJson(order));
        combat.setTotalDamage(combat.getTotalDamage() != null ? combat.getTotalDamage() + Math.max(0, hpChange) : Math.max(0, hpChange));
        return combatRepository.save(combat);
    }

    /**
     * 标记角色被击败
     */
    @Transactional
    public DndCombat defeatCharacter(String sessionId, String characterId) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));

        List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());

        for (DndCombat.InitiativeEntry entry : order) {
            if (entry.getCharacterId().equals(characterId)) {
                entry.setIsDefeated(true);
                entry.setCurrentHp(0);
                break;
            }
        }

        combat.setInitiativeOrder(toJson(order));
        return combatRepository.save(combat);
    }

    /**
     * 治疗角色
     */
    @Transactional
    public DndCombat healCharacter(String sessionId, String characterId, int healing) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));

        List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());

        for (DndCombat.InitiativeEntry entry : order) {
            if (entry.getCharacterId().equals(characterId)) {
                int currentHp = entry.getCurrentHp() != null ? entry.getCurrentHp() : 0;
                int maxHp = entry.getMaxHp() != null ? entry.getMaxHp() : currentHp;
                int newHp = Math.min(currentHp + healing, maxHp);

                entry.setCurrentHp(newHp);
                if (newHp > 0) {
                    entry.setIsDefeated(false);
                    // 移除昏迷状态
                    conditionService.removeCondition(sessionId, characterId, DndCondition.Types.UNCONSCIOUS);
                }
                break;
            }
        }

        combat.setInitiativeOrder(toJson(order));
        return combatRepository.save(combat);
    }

    /**
     * 暂停战斗
     */
    @Transactional
    public DndCombat pauseCombat(String sessionId) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));
        combat.setStatus(DndCombat.Status.PAUSED);
        return combatRepository.save(combat);
    }

    /**
     * 继续战斗
     */
    @Transactional
    public DndCombat resumeCombat(String sessionId) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有暂停的战斗"));
        combat.setStatus(DndCombat.Status.ACTIVE);
        return combatRepository.save(combat);
    }

    /**
     * 结束战斗
     */
    @Transactional
    public DndCombat endCombat(String sessionId) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));

        combat.setStatus(DndCombat.Status.ENDED);
        combat.setEndedAt(LocalDateTime.now());

        // 清除战斗状态
        conditionService.clearSessionConditions(sessionId);

        return combatRepository.save(combat);
    }

    /**
     * 获取当前行动者
     */
    public Optional<DndCombat.InitiativeEntry> getCurrentActor(String sessionId) {
        return combatRepository.findActiveBySessionId(sessionId)
                .map(combat -> {
                    List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());
                    int idx = combat.getCurrentTurnIndex();
                    if (idx >= 0 && idx < order.size()) {
                        return order.get(idx);
                    }
                    return null;
                });
    }

    /**
     * 获取战斗统计
     */
    public Map<String, Object> getCombatStats(String sessionId) {
        Map<String, Object> stats = new HashMap<>();

        combatRepository.findActiveBySessionId(sessionId).ifPresent(combat -> {
            stats.put("combatName", combat.getCombatName());
            stats.put("status", combat.getStatus());
            stats.put("currentRound", combat.getCurrentRound());
            stats.put("totalRolls", combat.getTotalRolls());
            stats.put("totalDamage", combat.getTotalDamage());

            List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());
            long activeCount = order.stream().filter(e -> !e.getIsDefeated()).count();
            long defeatedCount = order.stream().filter(DndCombat.InitiativeEntry::getIsDefeated).count();

            stats.put("activeParticipants", activeCount);
            stats.put("defeatedParticipants", defeatedCount);
            stats.put("totalParticipants", order.size());
        });

        return stats;
    }

    /**
     * 添加参与者到现有战斗
     */
    @Transactional
    public DndCombat addParticipant(String sessionId, String characterId) {
        DndCombat combat = combatRepository.findActiveBySessionId(sessionId)
                .orElseThrow(() -> new IllegalStateException("没有进行中的战斗"));

        List<DndCombat.InitiativeEntry> order = fromJson(combat.getInitiativeOrder());

        // 检查是否已在战斗中
        boolean exists = order.stream().anyMatch(e -> e.getCharacterId().equals(characterId));
        if (exists) {
            return combat;
        }

        // 获取角色
        DndCharacter ch = characterRepository.findByCharacterId(characterId)
                .orElseThrow(() -> new IllegalArgumentException("角色不存在"));

        // 投掷先攻
        DndRollService.RollResult rollResult = rollService.roll(
                sessionId, ch.getCharacterId(), ch.getName(),
                "SYSTEM", "d20", "INITIATIVE", "加入战斗先攻投掷"
        );

        int roll = rollResult.total;
        int dexMod = (ch.getDexterity() - 10) / 2;
        int bonus = ch.getInitiativeBonus() != null ? ch.getInitiativeBonus() : 0;
        int total = roll + Math.max(bonus, dexMod);

        DndCombat.InitiativeEntry newEntry = DndCombat.InitiativeEntry.builder()
                .characterId(ch.getCharacterId())
                .characterName(ch.getName())
                .characterType(ch.getType())
                .initiativeRoll(roll)
                .initiative(bonus)
                .totalInitiative(total)
                .isActive(false)
                .hasActed(true) // 新加入者本轮跳过
                .isDefeated(false)
                .currentHp(ch.getCurrentHp())
                .maxHp(ch.getMaxHp())
                .build();

        order.add(newEntry);

        // 重新排序
        order.sort((a, b) -> {
            int cmp = b.getTotalInitiative().compareTo(a.getTotalInitiative());
            if (cmp != 0) return cmp;
            return b.getInitiative().compareTo(a.getInitiative());
        });

        combat.setInitiativeOrder(toJson(order));
        return combatRepository.save(combat);
    }

    /**
     * JSON 辅助方法
     */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("JSON序列化失败", e);
            return "[]";
        }
    }

    private <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("JSON反序列化失败", e);
            try {
                return clazz.getDeclaredConstructor().newInstance();
            } catch (Exception ex) {
                return null;
            }
        }
    }

    private List<DndCombat.InitiativeEntry> fromJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<DndCombat.InitiativeEntry>>() {});
        } catch (JsonProcessingException e) {
            log.error("JSON反序列化失败", e);
            return new ArrayList<>();
        }
    }
}
