package com.fengling.remote.service;

import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.CharacterRelation;
import com.fengling.remote.entity.AiCharacter;
import com.fengling.remote.repository.AiCharacterRepository;
import com.fengling.remote.repository.CharacterRelationRepository;
import com.fengling.remote.repository.DndCharacterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 强迫/告白计算器
 * 处理恋人关系的告白和强迫逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoercionCalculator {

    private final DndCharacterRepository characterRepository;
    private final AiCharacterRepository aiCharacterRepository;
    private final CharacterRelationRepository relationRepository;
    private final ImpressionService impressionService;

    // 职业物理权重映射
    private static final Map<String, Double> PHYSICAL_WEIGHT_MAP;
    static {
        PHYSICAL_WEIGHT_MAP = new HashMap<>();
        PHYSICAL_WEIGHT_MAP.put("BARBARIAN", 0.6);
        PHYSICAL_WEIGHT_MAP.put("FIGHTER", 0.6);
        PHYSICAL_WEIGHT_MAP.put("PALADIN", 0.5);
        PHYSICAL_WEIGHT_MAP.put("MONK", 0.5);
        PHYSICAL_WEIGHT_MAP.put("RANGER", 0.4);
        PHYSICAL_WEIGHT_MAP.put("ROGUE", 0.4);
        PHYSICAL_WEIGHT_MAP.put("CLERIC", 0.3);
        PHYSICAL_WEIGHT_MAP.put("DRUID", 0.3);
        PHYSICAL_WEIGHT_MAP.put("WARLOCK", 0.3);
        PHYSICAL_WEIGHT_MAP.put("WIZARD", 0.2);
        PHYSICAL_WEIGHT_MAP.put("SORCERER", 0.2);
        PHYSICAL_WEIGHT_MAP.put("BARD", 0.2);
    }

    private static final double CHARM_WEIGHT = 0.3;
    private static final double BASE_COERCION_SUCCESS = 50.0;

    /**
     * 告白结果
     */
    public record ProposalResult(
            boolean success,
            int impressionChange,
            String message,
            String loverStatus,
            int cooldownHours
    ) {}

    /**
     * 强迫结果
     */
    public record CoercionResult(
            boolean success,
            int impressionChange,
            String message,
            boolean isForcedLover,
            String loverStatus
    ) {}

    /**
     * 计算告白成功率
     * @param playerId 玩家角色ID
     * @param targetNpcId 目标NPC ID
     * @return 成功率 (0-100)
     */
    public double calculateProposalSuccessRate(String playerId, String targetNpcId) {
        DndCharacter player = characterRepository.findByCharacterId(playerId).orElse(null);
        DndCharacter target = characterRepository.findByCharacterId(targetNpcId).orElse(null);

        if (player == null || target == null) {
            log.warn("角色不存在: playerId={}, targetNpcId={}", playerId, targetNpcId);
            return 0;
        }

        // 魅力修正
        int charismaMod = calculateModifier(player.getCharisma());
        double charmBonus = charismaMod * 1.5;

        // 当前印象值修正
        int currentImpression = impressionService.getImpression(targetNpcId);
        double impressionModifier = (currentImpression + 100) / 4.0; // -25 ~ +25

        // 目标NPC意志力
        Double targetWillpower = getAdvancedAttribute(target, "willpower");
        double resistance = targetWillpower != null ? (100 - targetWillpower) / 5.0 : 10;

        // 成功率计算
        double successRate = BASE_COERCION_SUCCESS + charmBonus + impressionModifier - resistance;
        successRate = Math.max(5, Math.min(95, successRate));

        log.info("告白成功率计算: playerId={}, targetNpcId={}, rate={}", playerId, targetNpcId, successRate);
        return successRate;
    }

    /**
     * 执行告白
     */
    public ProposalResult executeProposal(String playerId, String targetNpcId, String method) {
        double successRate = calculateProposalSuccessRate(playerId, targetNpcId);
        boolean success = Math.random() * 100 < successRate;

        int impressionChange;
        String message;
        String loverStatus = null;
        int cooldownHours = 72;

        if (success) {
            // 告白成功
            impressionChange = 10;
            impressionService.modifyImpression(targetNpcId, impressionChange);
            message = "告白成功！对方接受了你的心意。";
            loverStatus = "NORMAL";

            // 更新恋人关系
            updateLoverRelation(playerId, targetNpcId, loverStatus);

        } else {
            // 告白失败
            impressionChange = -5;
            impressionService.modifyImpression(targetNpcId, impressionChange);
            message = "告白失败了...对方似乎还需要更多时间考虑。";
            cooldownHours = 72;
        }

        log.info("告白执行: playerId={}, targetNpcId={}, success={}, impressionChange={}",
                playerId, targetNpcId, success, impressionChange);

        return new ProposalResult(success, impressionChange, message, loverStatus, cooldownHours);
    }

    /**
     * 计算强迫成功率（职业差异化）
     * @param playerId 玩家角色ID
     * @param targetNpcId 目标NPC ID
     * @return 成功率 (0-100)
     */
    public double calculateCoercionSuccessRate(String playerId, String targetNpcId) {
        DndCharacter player = characterRepository.findByCharacterId(playerId).orElse(null);
        DndCharacter target = characterRepository.findByCharacterId(targetNpcId).orElse(null);

        if (player == null || target == null) {
            log.warn("角色不存在: playerId={}, targetNpcId={}", playerId, targetNpcId);
            return 0;
        }

        // 职业物理权重
        String characterClass = player.getCharacterClass();
        double physicalWeight = PHYSICAL_WEIGHT_MAP.getOrDefault(
                characterClass != null ? characterClass.toUpperCase() : "", 0.4);
        double mentalWeight = 1 - physicalWeight - CHARM_WEIGHT;

        // 物理力量
        double physicalPower = (calculateModifier(player.getStrength())
                + calculateModifier(player.getConstitution())
                + calculateModifier(player.getDexterity())) / 3.0;

        // 精神力量
        double mentalPower = (calculateModifier(player.getIntelligence())
                + calculateModifier(player.getWisdom())
                + calculateModifier(player.getCharisma())) / 3.0;

        // 魅力力量
        double charmPower = calculateModifier(player.getCharisma());

        // 综合力量
        double totalPower = physicalPower * physicalWeight
                + mentalPower * mentalWeight
                + charmPower * CHARM_WEIGHT;

        // 等级加成
        int levelBonus = (player.getLevel() - target.getLevel()) * 3;

        // 目标NPC意志力抗性
        Double targetWillpower = getAdvancedAttribute(target, "willpower");
        double npcResistance = targetWillpower != null ? targetWillpower / 10.0 : 6;

        // 成功率计算
        double successRate = BASE_COERCION_SUCCESS + totalPower + levelBonus - npcResistance;
        successRate = Math.max(5, Math.min(95, successRate));

        log.info("强迫成功率计算: playerId={}, targetNpcId={}, class={}, rate={}",
                playerId, targetNpcId, characterClass, successRate);

        return successRate;
    }

    /**
     * 执行强迫
     */
    public CoercionResult executeCoercion(String playerId, String targetNpcId) {
        double successRate = calculateCoercionSuccessRate(playerId, targetNpcId);
        boolean success = Math.random() * 100 < successRate;

        int impressionChange;
        String message;
        boolean isForcedLover = false;
        String loverStatus = null;

        if (success) {
            // 强迫成功
            impressionChange = -10;
            impressionService.modifyImpression(targetNpcId, impressionChange);
            message = "你成功地让对方屈从了...";
            isForcedLover = true;
            loverStatus = "FORCED";

            // 更新恋人关系
            updateLoverRelation(playerId, targetNpcId, loverStatus);

        } else {
            // 强迫失败
            impressionChange = -20;
            impressionService.modifyImpression(targetNpcId, impressionChange);
            message = "对方反抗了你的强迫，关系变得更加紧张...";
        }

        log.info("强迫执行: playerId={}, targetNpcId={}, success={}, impressionChange={}",
                playerId, targetNpcId, success, impressionChange);

        return new CoercionResult(success, impressionChange, message, isForcedLover, loverStatus);
    }

    /**
     * 处理告白冷却检查
     */
    public boolean canPropose(String npcId) {
        Optional<CharacterRelation> relation = relationRepository.findByCharacterId(npcId);
        if (relation.isEmpty()) return true;

        CharacterRelation rel = relation.get();
        return rel.canProposeAgain();
    }

    /**
     * 获取剩余冷却时间（小时）
     */
    public long getRemainingCooldownHours(String npcId) {
        Optional<CharacterRelation> relation = relationRepository.findByCharacterId(npcId);
        if (relation.isEmpty()) return 0;

        return relation.get().getRemainingCooldownHours();
    }

    /**
     * 更新恋人关系
     */
    private void updateLoverRelation(String playerId, String npcId, String loverStatus) {
        // 获取或创建关系
        CharacterRelation relation = relationRepository.findByCharacterId(npcId)
                .orElse(CharacterRelation.builder()
                        .characterId(npcId)
                        .relationType("LOVER")
                        .build());

        relation.setRelationType("LOVER");
        relation.setLoverStatus(loverStatus);
        relation.setIsLover(true);
        relation.setLastRejectedTime(null); // 清除拒绝标记

        relationRepository.save(relation);
    }

    /**
     * 拒绝告白处理
     */
    public void handleRejection(String npcId) {
        Optional<CharacterRelation> relation = relationRepository.findByCharacterId(npcId);
        CharacterRelation rel;

        if (relation.isEmpty()) {
            rel = CharacterRelation.builder()
                    .characterId(npcId)
                    .relationType("FRIEND")
                    .build();
        } else {
            rel = relation.get();
        }

        // 增加拒绝次数
        int rejectCount = rel.getRejectCount() + 1;
        rel.setRejectCount(rejectCount);

        // 设置冷却时间
        long cooldownHours = switch (rejectCount) {
            case 1 -> 72;
            case 2 -> 168; // 7天
            default -> 336; // 14天
        };

        rel.setLastRejectedTime(java.time.LocalDateTime.now().minusHours(cooldownHours + 1));
        rel.setProposalCooldownUntil(java.time.LocalDateTime.now().plusHours(cooldownHours));

        // 第3次拒绝后，NPC可能离开
        if (rejectCount >= 3) {
            rel.setMayLeave(true);
        }

        relationRepository.save(rel);
        log.info("拒绝处理: npcId={}, rejectCount={}, cooldownHours={}", npcId, rejectCount, cooldownHours);
    }

    /**
     * 获取高级属性
     */
    private Double getAdvancedAttribute(DndCharacter character, String attributeName) {
        // 尝试从AiCharacter获取高级属性
        Optional<AiCharacter> aiChar = aiCharacterRepository.findByCharacterId(character.getCharacterId());
        if (aiChar.isPresent()) {
            AiCharacter ai = aiChar.get();
            return switch (attributeName) {
                case "purity" -> ai.getPurity() != null ? ai.getPurity().doubleValue() : null;
                case "willpower" -> ai.getWillpower() != null ? ai.getWillpower().doubleValue() : null;
                case "sexualAwareness" -> ai.getSexualAwareness() != null ? ai.getSexualAwareness().doubleValue() : null;
                case "lewdness" -> ai.getLewdness() != null ? ai.getLewdness().doubleValue() : null;
                default -> null;
            };
        }
        return null;
    }

    /**
     * 计算属性修正值
     */
    private int calculateModifier(Integer score) {
        if (score == null) return 0;
        return (score - 10) / 2;
    }
}
