package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.constant.ImpressionThresholds;
import com.fengling.remote.entity.CharacterRelation;
import com.fengling.remote.repository.CharacterRelationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 印象值管理服务
 * 处理印象值变化、关系升级、DND魅力检定等逻辑
 * 
 * 所有阈值常量统一引用 ImpressionThresholds 类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImpressionService {

    private final ObjectMapper objectMapper;
    private final RelationPromptService relationPromptService;
    private final CharacterRelationRepository characterRelationRepository;

    // ========== 引用 ImpressionThresholds 常量 ==========

    /** 印象值范围 - 引用常量类 */
    public static final int MIN_IMPRESSION = ImpressionThresholds.MIN_IMPRESSION;
    public static final int MAX_IMPRESSION = ImpressionThresholds.MAX_IMPRESSION;

    /** 关系升级阈值 - 引用常量类（60=可升级为恋人） */
    public static final int PROMOTE_THRESHOLD = ImpressionThresholds.FRIEND_CLOSE;

    /** 恋人细分阈值 - 引用常量类 */
    public static final int SOULMATE_THRESHOLD = ImpressionThresholds.LOVER_LEVEL_DEEP;
    public static final int CLOSE_LOVER_THRESHOLD = ImpressionThresholds.LOVER_LEVEL_LOVE;
    public static final int PASSIONATE_THRESHOLD = ImpressionThresholds.LOVER_LEVEL_LIKE;

    // ========== 印象值变化常量（服务私有，非共享）==========

    /** 友好行为 */
    public static final int GIFT_HELP_IMPRESSION = 15;    // 帮助/送礼物
    public static final int KIND_WORDS_IMPRESSION = 5;    // 温柔对话
    public static final int EXPRESSION_ACCEPTED_IMPRESSION = 8; // 表达喜欢被接受
    public static final int NORMAL_TALK_IMPRESSION = 1;    // 普通对话
    public static final int KEY_HELP_IMPRESSION = 20;     // 关键时刻帮助

    /** 恶劣行为 */
    public static final int FORCE_REJECT_IMPRESSION = -15;  // 强迫被拒绝后继续
    public static final int FORCE_SUCCESS_IMPRESSION = -10; // 强迫成功
    public static final int FORCE_FAIL_IMPRESSION = -20;   // 强迫失败
    public static final int BAD_ACTION_IMPRESSION = -30;    // 做坏事
    public static final int CONTINUE_CRUEL_IMPRESSION = -25; // 继续恶劣（恐惧依赖）

    /** 拒绝时印象损失 */
    public static final int REJECT_IMPRESSION = -5;  // 直接拒绝印象值损失

    // ========== 魅力检定常量（服务私有）==========

    /** 基础DC */
    public static final int BASE_DC = 10;

    /** 印象值调整 */
    public static final int IMPRESSION_NEGATIVE_ADJUST = 5;      // 印象 -1 ~ -20
    public static final int IMPRESSION_HOSTILE_ADJUST = 10;    // 印象 -21 ~ -50
    public static final int IMPRESSION_ENEMY_ADJUST = 15;      // 印象 < -50

    // ========== 印象历史记录 ==========

    /**
     * 印象变化记录
     */
    public static class ImpressionRecord {
        public int impression;
        public String reason;
        public LocalDateTime time;

        public ImpressionRecord(int impression, String reason) {
            this.impression = impression;
            this.reason = reason;
            this.time = LocalDateTime.now();
        }
    }

    // ========== 核心方法 ==========

    /**
     * 计算魅力调整值（基于DND规则）
     * 魅力调整值 = (魅力值 - 10) / 2
     */
    public int getCharismaModifier(Integer charisma) {
        if (charisma == null) return 0;
        return (charisma - 10) / 2;
    }

    /**
     * 计算DC难度
     * DC = 10 + 印象调整 + 性格调整 + 魅力调整
     */
    public int calculateDC(int impression, int personalityBonus, int charisma) {
        int dc = BASE_DC;

        // 印象调整
        if (impression > -20) {
            dc += 0; // 无调整
        } else if (impression > -50) {
            dc += IMPRESSION_HOSTILE_ADJUST;
        } else {
            dc += IMPRESSION_ENEMY_ADJUST;
        }

        // 性格调整（可以传入角色性格的影响）
        dc += personalityBonus;

        // 魅力调整（魅力越高，越容易被说服，DC降低）
        int chaMod = getCharismaModifier(charisma);
        dc -= chaMod; // 魅力调整值为正时降低DC

        return Math.max(1, dc); // 最低DC为1
    }

    /**
     * 执行魅力检定
     * 返回 {成功, 掷骰结果, DC}
     */
    public Map<String, Object> rollCharismaCheck(int charismaModifier) {
        // 模拟1d20掷骰
        int roll = (int) (Math.random() * 20) + 1;
        int total = roll + charismaModifier;

        return Map.of(
            "roll", roll,
            "modifier", charismaModifier,
            "total", total
        );
    }

    /**
     * 更新印象值
     */
    public int updateImpression(CharacterRelation relation, int change, String reason) {
        int current = relation.getImpression() != null ? relation.getImpression() : 0;
        int newImpression = Math.max(MIN_IMPRESSION, Math.min(MAX_IMPRESSION, current + change));
        relation.setImpression(newImpression);

        // 更新印象等级
        relation.setImpressionLevel(relationPromptService.getImpressionLevel(newImpression));

        // 记录历史
        addImpressionHistory(relation, change, reason);

        log.info("印象值更新: {} -> {} (变化{}: {})", current, newImpression, change, reason);
        return newImpression;
    }

    /**
     * 根据角色ID获取印象值
     */
    public int getImpression(String characterId) {
        Optional<CharacterRelation> relation = characterRelationRepository.findByCharacterId(characterId);
        return relation.map(r -> r.getImpression() != null ? r.getImpression() : 0).orElse(0);
    }

    /**
     * 根据角色ID修改印象值
     */
    public void modifyImpression(String characterId, int change) {
        Optional<CharacterRelation> relationOpt = characterRelationRepository.findByCharacterId(characterId);
        if (relationOpt.isPresent()) {
            CharacterRelation relation = relationOpt.get();
            updateImpression(relation, change, "印象调整");
            characterRelationRepository.save(relation);
        }
    }

    /**
     * 添加印象历史记录
     */
    public void addImpressionHistory(CharacterRelation relation, int change, String reason) {
        List<ImpressionRecord> history = getImpressionHistory(relation);
        history.add(new ImpressionRecord(change, reason));

        // 只保留最近100条记录
        if (history.size() > 100) {
            history = history.subList(history.size() - 100, history.size());
        }

        try {
            relation.setImpressionHistory(objectMapper.writeValueAsString(history));
        } catch (JsonProcessingException e) {
            log.error("序列化印象历史失败", e);
        }
    }

    /**
     * 获取印象历史
     */
    public List<ImpressionRecord> getImpressionHistory(CharacterRelation relation) {
        if (relation.getImpressionHistory() == null || relation.getImpressionHistory().isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(relation.getImpressionHistory(),
                new TypeReference<List<ImpressionRecord>>() {});
        } catch (JsonProcessingException e) {
            log.error("解析印象历史失败", e);
            return new ArrayList<>();
        }
    }

    // ========== 关系升级判断 ==========

    /**
     * 判断是否可以直接升级为爱人
     */
    public boolean canPromoteToLover(CharacterRelation relation) {
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        return impression >= PROMOTE_THRESHOLD;
    }

    /**
     * 判断是否需要犹豫期
     */
    public boolean needsHesitation(CharacterRelation relation) {
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        return impression >= 0 && impression < PROMOTE_THRESHOLD;
    }

    /**
     * 判断是否直接拒绝
     */
    public boolean shouldReject(CharacterRelation relation) {
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        return impression < 0;
    }

    /**
     * 升级为爱人
     */
    public void promoteToLover(CharacterRelation relation, boolean wasForced) {
        relation.setRelationType("LOVER");
        relation.setWasForced(wasForced);

        if (wasForced) {
            // 强迫升级
            relation.setLoverStatus("FORCED");
            relation.setCruelCount(relation.getCruelCount() != null ? relation.getCruelCount() + 1 : 1);
            // 记录严重创伤（30点）
            relation.recordTrauma(30);
            // 印象值已经在魅力检定时扣除
        } else {
            // 正常升级
            relation.setLoverStatus("NORMAL");
            // 印象值保持不变，正常累积
        }

        // 更新关系名称
        updateRelationName(relation);
        log.info("关系升级为爱人: relationId={}, wasForced={}", relation.getRelationId(), wasForced);
    }

    // ========== 创伤恢复系统方法 ==========

    /**
     * 获取创伤恢复Prompt片段
     */
    public String buildTraumaPrompt(CharacterRelation relation) {
        if (!"LOVER".equals(relation.getRelationType())) {
            return "";
        }

        int traumaResidue = relation.getTraumaResidue() != null ? relation.getTraumaResidue() : 100;
        String stage = relation.getRecoveryStage();

        StringBuilder sb = new StringBuilder();
        sb.append("\n【创伤状态】\n");

        switch (stage) {
            case CharacterRelation.STAGE_FORGET -> {
                // 几乎遗忘：选择性遗忘
                sb.append("过去的创伤已经淡忘，现在全心投入这段感情。\n");
                sb.append("偶尔在某个瞬间会想起过去，但已经不再困扰。\n");
            }
            case CharacterRelation.STAGE_RESIDUE -> {
                // 记忆残留：偶尔不安
                sb.append("过去的经历仍留有痕迹，偶尔会想起。\n");
                sb.append("有时候会有些不安，但相信你会继续对我好。\n");
                sb.append("语气可以偶尔流露一丝不安或犹豫。\n");
            }
            case CharacterRelation.STAGE_RECOVERY -> {
                // 渐进恢复：犹豫、试探
                sb.append("过去的创伤正在愈合，但仍需要时间和更多的善意。\n");
                sb.append("对你的一些行为会感到不安，会小心翼翼观察。\n");
                sb.append("会试探性地接受你的好意，但不会完全敞开心扉。\n");
                sb.append("语气犹豫、试探，偶尔流露不安。\n");
            }
            case CharacterRelation.STAGE_ACUTE -> {
                // 急性期：强烈创伤
                sb.append("过去的创伤仍然深刻，需要更多时间。\n");
                sb.append("内心深处仍有恐惧和不安，很难完全信任。\n");
                sb.append("对你的一些言行会非常敏感。\n");
                sb.append("语气颤抖、恐惧、被动接受，不会主动表达。\n");
            }
            default -> {
                sb.append("目前状态良好。\n");
            }
        }

        return sb.toString();
    }

    /**
     * 检查创伤恢复进度
     * 每N次互动自动调用此方法
     */
    public void checkTraumaRecovery(CharacterRelation relation) {
        // 恢复速度：每50次善待互动，traumaResidue恢复10点
        int kindCount = relation.getKindCount() != null ? relation.getKindCount() : 0;
        int traumaResidue = relation.getTraumaResidue() != null ? relation.getTraumaResidue() : 100;

        // 计算理论恢复值
        int recoveryExpected = Math.min(100, kindCount * 2); // 每1次善待=2点恢复
        int actualRecovery = (recoveryExpected > traumaResidue) ? (recoveryExpected - traumaResidue) : 0;

        // 实际恢复（取理论值和当前值的差，但不能超过）
        if (traumaResidue < recoveryExpected) {
            relation.setTraumaResidue(recoveryExpected);
        }

        log.info("创伤恢复检查: relationId={}, kindCount={}, traumaResidue={}",
            relation.getRelationId(), kindCount, relation.getTraumaResidue());
    }

    /**
     * 更新关系名称
     */
    public void updateRelationName(CharacterRelation relation) {
        String relationType = relation.getRelationType();
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        if ("FRIEND".equals(relationType)) {
            relation.setRelationName(relation.getImpressionLevel());
        } else if ("LOVER".equals(relationType)) {
            String loverLevel = relationPromptService.getLoverLevel(impression);
            String loverStatus = relation.getLoverStatus();

            if ("FEARFUL".equals(loverStatus)) {
                relation.setRelationName("恐惧依赖恋人");
            } else if ("ANXIOUS".equals(loverStatus)) {
                relation.setRelationName("疑虑恋人");
            } else if ("FORCED".equals(loverStatus)) {
                relation.setRelationName("被迫恋人");
            } else {
                relation.setRelationName(loverLevel);
            }
        }
    }

    // ========== 恋人状态转换 ==========

    /**
     * 检查并更新恋人状态
     * 根据印象值和行为历史判断是否需要状态转换
     */
    public void updateLoverStatus(CharacterRelation relation) {
        if (!"LOVER".equals(relation.getRelationType())) {
            return;
        }

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        String currentStatus = relation.getLoverStatus();
        Integer cruelCount = relation.getCruelCount() != null ? relation.getCruelCount() : 0;
        Integer kindCount = relation.getKindCount() != null ? relation.getKindCount() : 0;

        // 检查循环斯德哥尔摩
        if (cruelCount >= 2 && kindCount >= 2) {
            // 存在循环行为
            if (impression < 30) {
                relation.setLoverStatus("FEARFUL");
                log.info("检测到循环斯德哥尔摩状态");
                updateRelationName(relation);
                return;
            }
        }

        // 检查被迫恋人恢复
        if ("FORCED".equals(currentStatus)) {
            if (impression >= 0 && impression < 20) {
                relation.setLoverStatus("ANXIOUS");
                log.info("被迫恋人 -> 疑虑恋人");
                updateRelationName(relation);
            } else if (impression >= 20) {
                relation.setLoverStatus("NORMAL");
                log.info("被迫恋人 -> 正常恋人");
                updateRelationName(relation);
            }
        }

        // 检查疑虑恋人恢复
        if ("ANXIOUS".equals(currentStatus)) {
            if (impression >= 20) {
                relation.setLoverStatus("NORMAL");
                log.info("疑虑恋人 -> 正常恋人");
                updateRelationName(relation);
            } else if (impression < 0) {
                relation.setLoverStatus("FORCED");
                log.info("疑虑恋人 -> 被迫恋人（恶化）");
                updateRelationName(relation);
            }
        }

        // 检查恐惧依赖恢复
        if ("FEARFUL".equals(currentStatus)) {
            if (impression >= 50 && kindCount > cruelCount * 2) {
                relation.setLoverStatus("NORMAL");
                log.info("恐惧依赖恋人 -> 正常恋人（恢复）");
                updateRelationName(relation);
            }
        }
    }

    // ========== 印象行为处理 ==========

    /**
     * 处理友好行为
     */
    public int handleKindAction(CharacterRelation relation, String actionType) {
        int change = switch (actionType) {
            case "GIFT", "HELP" -> GIFT_HELP_IMPRESSION;
            case "KEY_HELP" -> KEY_HELP_IMPRESSION;
            case "KIND_WORDS" -> KIND_WORDS_IMPRESSION;
            case "EXPRESSION_ACCEPTED" -> EXPRESSION_ACCEPTED_IMPRESSION;
            default -> NORMAL_TALK_IMPRESSION;
        };

        updateImpression(relation, change, "友好行为: " + actionType);
        relation.setKindCount(relation.getKindCount() != null ? relation.getKindCount() + 1 : 1);

        // 更新恋人状态
        updateLoverStatus(relation);
        updateRelationName(relation);

        return change;
    }

    /**
     * 处理恶劣行为
     */
    public int handleCruelAction(CharacterRelation relation, String actionType) {
        int change = switch (actionType) {
            case "FORCE_REJECT" -> FORCE_REJECT_IMPRESSION;
            case "BAD_ACTION" -> BAD_ACTION_IMPRESSION;
            case "CONTINUE_CRUEL" -> CONTINUE_CRUEL_IMPRESSION;
            default -> FORCE_REJECT_IMPRESSION;
        };

        updateImpression(relation, change, "恶劣行为: " + actionType);
        relation.setCruelCount(relation.getCruelCount() != null ? relation.getCruelCount() + 1 : 1);

        // 更新恋人状态
        updateLoverStatus(relation);
        updateRelationName(relation);

        return change;
    }

    /**
     * 处理表白被拒绝
     */
    public int handleRejectedProposal(CharacterRelation relation) {
        return updateImpression(relation, REJECT_IMPRESSION, "表白被拒绝");
    }

    /**
     * 处理强迫魅力检定成功
     */
    public void handleForcedSuccess(CharacterRelation relation) {
        updateImpression(relation, FORCE_SUCCESS_IMPRESSION, "强迫升级成功（印象降低）");
        relation.setWasForced(true);
        relation.setLoverStatus("FORCED");
        relation.setCruelCount(relation.getCruelCount() != null ? relation.getCruelCount() + 1 : 1);
        updateRelationName(relation);
    }

    /**
     * 处理强迫魅力检定失败
     */
    public int handleForcedFail(CharacterRelation relation) {
        int change = updateImpression(relation, FORCE_FAIL_IMPRESSION, "强迫升级失败（愤怒拒绝）");
        relation.setCruelCount(relation.getCruelCount() != null ? relation.getCruelCount() + 1 : 1);
        updateRelationName(relation);
        return change;
    }

    // ========== 辅助方法 ==========

    /**
     * 获取状态描述
     */
    public String getStatusDescription(CharacterRelation relation) {
        String relationType = relation.getRelationType();
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        if ("FRIEND".equals(relationType)) {
            return String.format("朋友 - %s（印象值: %d）", relation.getImpressionLevel(), impression);
        } else {
            String loverStatus = relation.getLoverStatus();
            String loverLevel = relationPromptService.getLoverLevel(impression);

            String statusDesc = switch (loverStatus) {
                case "FEARFUL" -> "恐惧依赖";
                case "ANXIOUS" -> "疑虑";
                case "FORCED" -> "被迫";
                default -> loverLevel;
            };

            return String.format("爱人 - %s（印象值: %d）", statusDesc, impression);
        }
    }

    // ========== 关系创建/查找 ==========

    /**
     * 查找或创建角色关系
     * 用于首次互动时自动创建 CharacterRelation
     *
     * @param characterId 角色ID
     * @param username 用户名
     * @param characterName 角色名称（可选，用于自动填充）
     * @return CharacterRelation 关系实体
     */
    public CharacterRelation findOrCreateRelation(String characterId, String username, String characterName) {
        // 尝试查找现有关系
        java.util.Optional<CharacterRelation> existing = characterRelationRepository
            .findByUsernameAndCharacterId(username, characterId);
        
        if (existing.isPresent()) {
            return existing.get();
        }
        
        // 不存在则创建新的
        CharacterRelation newRelation = CharacterRelation.builder()
            .relationId("rel-" + java.util.UUID.randomUUID().toString().substring(0, 8))
            .username(username)
            .characterId(characterId)
            .relationType("FRIEND")
            .relationName("相识")
            .impression(0)
            .impressionLevel("相识")
            .loverStatus("NORMAL")
            .wasForced(false)
            .kindCount(0)
            .cruelCount(0)
            .flirtCount(0)
            .traumaResidue(100)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        newRelation = characterRelationRepository.save(newRelation);
        log.info("创建新角色关系: relationId={}, characterId={}, username={}", 
            newRelation.getRelationId(), characterId, username);
        
        return newRelation;
    }

    // ========== 游戏内每日恢复系统 ==========

    /**
     * 处理游戏内每日恢复
     * 在 DND 场景中，当游戏内时间经过"一天"（如长休息/睡觉）时调用
     *
     * @param sessionId 剧本ID
     * @return 恢复报告
     */
    public String processDailyRecovery(String sessionId) {
        List<CharacterRelation> relations = characterRelationRepository.findAll();
        List<String> reports = new ArrayList<>();

        for (CharacterRelation relation : relations) {
            if (!"LOVER".equals(relation.getRelationType())) {
                continue;
            }

            String loverStatus = relation.getLoverStatus();
            Integer impression = relation.getImpression();
            if (impression == null) impression = 0;

            // 1. 印象值每日变化
            int dailyChange = 0;
            String reason = "";

            switch (loverStatus) {
                case "FORCED" -> {
                    // 强迫关系：印象缓慢上升
                    dailyChange = (int) (Math.random() * 3) + 1; // 1~3
                    reason = "新的一天，恐惧中产生了一丝依赖";
                }
                case "FEARFUL" -> {
                    // 恐惧依赖：印象缓慢上升（如果没被继续伤害）
                    LocalDateTime lastCruel = relation.getLastCruelActionAt();
                    if (lastCruel != null) {
                        // 最近有恶劣行为，印象下降
                        dailyChange = (int) (Math.random() * 5) + 3; // -8~-3
                        reason = "昨夜的恐惧仍在心头萦绕";
                    } else {
                        // 没有恶劣行为，印象小幅回升
                        dailyChange = (int) (Math.random() * 2) + 1; // 1~2
                        reason = "安静的一夜，恐惧稍稍缓解";
                    }
                }
                case "ANXIOUS" -> {
                    // 疑虑状态：印象缓慢上升
                    dailyChange = (int) (Math.random() * 3) + 1; // 1~3
                    reason = "疑虑中带着一丝期待";
                }
                case "NORMAL" -> {
                    // 正常恋人：印象自然稳定，偶尔小幅上升
                    if (Math.random() < 0.3) {
                        dailyChange = (int) (Math.random() * 2) + 1; // 30%概率 +1~2
                        reason = "新的一天，对你的思念更深了";
                    }
                }
            }

            // 应用印象值变化
            if (dailyChange != 0) {
                int newImpression = Math.max(-100, Math.min(100, impression + dailyChange));
                relation.setImpression(newImpression);
                updateRelationName(relation);
            }

            // 2. 创伤残留每日衰减（自然恢复）
            Integer traumaResidue = relation.getTraumaResidue();
            if (traumaResidue != null && traumaResidue < 100) {
                // 每日自然恢复5点
                int newTrauma = Math.min(100, traumaResidue + 5);
                relation.setTraumaResidue(newTrauma);
            }

            characterRelationRepository.save(relation);

            // 生成个人报告
            if (dailyChange != 0 || traumaResidue == null || traumaResidue < 100) {
                String traumaInfo = "";
                if (traumaResidue != null && traumaResidue < 100) {
                    traumaInfo = String.format("（创伤残留: %d%%）", relation.getTraumaResidue());
                }
                reports.add(String.format("- %s: %s %+d，当前印象%d %s",
                    relation.getCharacterId() != null ? relation.getCharacterId() : "未知",
                    reason, dailyChange, impression + dailyChange, traumaInfo));
            }
        }

        if (reports.isEmpty()) {
            return "一夜无事，关系维持原样。";
        }

        return "【一夜过后】\n" + String.join("\n", reports);
    }
}
