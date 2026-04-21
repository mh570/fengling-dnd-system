package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色关系实体 - 记录玩家与角色的互动历史和关系
 *
 * 支持功能：
 * 1. 印象值系统 (-100 ~ 100)
 * 2. 关系类型：FRIEND / LOVER / ENEMY / NEUTRAL
 * 3. 恋人状态：NORMAL / FORCED / ANXIOUS / FEARFUL
 * 4. 互动统计：善行次数、恶劣次数、调情次数
 * 5. 关系记忆：印象历史、角色对玩家的记忆
 *
 * @author 凌
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "character_relations", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"username", "character_id"})
})
public class CharacterRelation {

    @Id
    @Column(name = "relation_id")
    private String relationId;

    /** 用户名 */
    @Column(name = "username", nullable = false)
    private String username;

    /** 角色ID */
    @Column(name = "character_id", nullable = false)
    private String characterId;

    /** 关系名称（如：亲密好友、知己、恋人等） */
    @Column(name = "relation_name")
    private String relationName;

    // ==================== 关系系统核心字段 ====================

    /**
     * 关系类型
     * FRIEND - 朋友
     * LOVER - 恋人
     * ENEMY - 敌人
     * NEUTRAL - 中立
     */
    @Column(name = "relation_type")
    private String relationType = "FRIEND";

    /**
     * 恋人状态（仅LOVER关系有效）
     * NORMAL - 健康恋爱
     * FORCED - 被强迫的恋爱
     * ANXIOUS - 焦虑依赖
     * FEARFUL - 恐惧依赖
     */
    @Column(name = "lover_status")
    private String loverStatus = "NORMAL";

    /**
     * 印象值 -100 ~ 100
     * 100 = 极度好感
     * 0 = 中立
     * -100 = 极度敌意
     */
    @Column(name = "impression")
    private Integer impression = 0;

    /**
     * 印象等级
     * 挚友 / 好友 / 熟识 / 相识 / 陌生 / 戒备 / 敌对
     */
    @Column(name = "impression_level")
    private String impressionLevel = "相识";

    /**
     * 是否曾被强迫升级（斯德哥尔摩触发）
     */
    @Column(name = "was_forced")
    private Boolean wasForced = false;

    /**
     * 恶劣行为次数（循环斯德哥尔摩计数）
     */
    @Column(name = "cruel_count")
    private Integer cruelCount = 0;

    // ==================== 创伤恢复系统 ====================

    /**
     * 创伤残留程度 0-100
     * 100 = 完全无创伤
     * 80-99 = 几乎遗忘
     * 50-79 = 记忆残留，偶尔不安
     * 20-49 = 中度残留，会主动提起
     * 0-19 = 严重创伤，未恢复
     */
    @Column(name = "trauma_residue")
    private Integer traumaResidue = 100;

    /**
     * 上次创伤发生时间
     */
    @Column(name = "last_trauma_at")
    private LocalDateTime lastTraumaAt;

    /**
     * 连续善待次数（恢复加速用）
     */
    @Column(name = "consecutive_kind_actions")
    private Integer consecutiveKindActions = 0;

    /**
     * 恢复进度计数
     */
    @Column(name = "recovery_progress")
    private Integer recoveryProgress = 0;

    /**
     * 上次友好互动时间（用于判断是否持续善待）
     */
    @Column(name = "last_kind_action_at")
    private LocalDateTime lastKindActionAt;

    /**
     * 上次恶劣互动时间（用于判断是否持续伤害）
     */
    @Column(name = "last_cruel_action_at")
    private LocalDateTime lastCruelActionAt;

    /**
     * 友好行为次数
     */
    @Column(name = "kind_count")
    private Integer kindCount = 0;

    /**
     * 调情次数
     */
    @Column(name = "flirt_count")
    private Integer flirtCount = 0;

    // ==================== 告白被拒绝系统 ====================

    /** 是否曾被玩家拒绝告白 */
    @Column(name = "proposal_rejected")
    private Boolean proposalRejected = false;

    /** 被拒绝次数 */
    @Column(name = "rejected_count")
    private Integer rejectedCount = 0;

    /** 最后被拒绝时间 */
    @Column(name = "rejected_at")
    private LocalDateTime rejectedAt;

    /** 是否处于被拒绝后的"疗伤期" */
    @Column(name = "in_healing_period")
    private Boolean inHealingPeriod = false;

    /** 印象历史记录（JSON格式） */
    @Column(name = "impression_history", columnDefinition = "TEXT")
    private String impressionHistory;

    /** 角色对用户的记忆（JSON格式） */
    @Column(name = "memory", columnDefinition = "TEXT")
    private String memory;

    // ==================== 基础关系字段 ====================

    /** 亲密度 0-100 */
    @Column(name = "intimacy")
    private Integer intimacy = 0;

    /** 信任度 0-100 */
    @Column(name = "trust")
    private Integer trust = 0;

    /** 互动次数 */
    @Column(name = "interaction_count")
    private Integer interactionCount = 0;

    /** 最后互动时间 */
    @Column(name = "last_interaction_at")
    private LocalDateTime lastInteractionAt;

    /** 相遇时间 */
    @Column(name = "met_at")
    private LocalDateTime metAt;

    /** 备注/用户笔记 */
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    // ==================== 互动统计 ====================

    /** 聊天气泡总数 */
    @Column(name = "total_messages")
    private Integer totalMessages = 0;

    /** 累计对话时长（分钟） */
    @Column(name = "total_chat_minutes")
    private Integer totalChatMinutes = 0;

    /** 偏好的AI模型 */
    @Column(name = "preferred_model")
    private String preferredModel;

    /** 创建时间 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ==================== 关系类型常量 ====================

    public static final String RELATION_FRIEND = "FRIEND";
    public static final String RELATION_LOVER = "LOVER";
    public static final String RELATION_ENEMY = "ENEMY";
    public static final String RELATION_NEUTRAL = "NEUTRAL";

    // 恋人状态常量
    public static final String LOVER_NORMAL = "NORMAL";
    public static final String LOVER_FORCED = "FORCED";
    public static final String LOVER_ANXIOUS = "ANXIOUS";
    public static final String LOVER_FEARFUL = "FEARFUL";

    // 创伤等级常量
    public static final int TRAUMA_ABSOLUTE = 0;      // 完全创伤
    public static final int TRAUMA_SEVERE = 20;       // 严重创伤
    public static final int TRAUMA_MODERATE = 50;    // 中度残留
    public static final int TRAUMA_LIGHT = 80;       // 轻微残留
    public static final int TRAUMA_NONE = 100;        // 完全恢复

    // 恢复阶段常量
    public static final String STAGE_ACUTE = "ACUTE";         // 急性期
    public static final String STAGE_RECOVERY = "RECOVERY";   // 渐进恢复
    public static final String STAGE_RESIDUE = "RESIDUE";     // 记忆残留
    public static final String STAGE_FORGET = "FORGET";       // 选择性遗忘

    // ========== 创伤恢复系统 ==========

    /**
     * 获取当前恢复阶段
     */
    public String getRecoveryStage() {
        if (traumaResidue == null) return STAGE_ACUTE;
        if (traumaResidue >= 80) return STAGE_FORGET;
        if (traumaResidue >= 50) return STAGE_RESIDUE;
        if (traumaResidue >= 20) return STAGE_RECOVERY;
        return STAGE_ACUTE;
    }

    /**
     * 获取创伤等级名称
     */
    public String getTraumaLevel() {
        if (traumaResidue == null || traumaResidue >= 80) return "几乎遗忘";
        if (traumaResidue >= 50) return "记忆残留";
        if (traumaResidue >= 20) return "中度残留";
        return "严重创伤";
    }

    /**
     * 记录一次创伤事件
     */
    public void recordTrauma(int intensity) {
        this.traumaResidue = Math.max(TRAUMA_ABSOLUTE, (traumaResidue != null ? traumaResidue : 100) - intensity);
        this.lastTraumaAt = LocalDateTime.now();
        this.consecutiveKindActions = 0;
        this.recoveryProgress = 0;
    }

    /**
     * 记录一次善待行为
     */
    public void recordKindAction() {
        this.kindCount = (this.kindCount != null ? this.kindCount : 0) + 1;
        this.consecutiveKindActions = (this.consecutiveKindActions != null ? this.consecutiveKindActions : 0) + 1;
        this.lastKindActionAt = LocalDateTime.now();
        this.recoveryProgress = (this.recoveryProgress != null ? this.recoveryProgress : 0) + 1;
        this.updateImpression(2);

        // 每10次善待，traumaResidue恢复5点
        if (this.recoveryProgress % 10 == 0) {
            this.traumaResidue = Math.min(TRAUMA_NONE, this.traumaResidue + 5);
        }

        // 连续善待加速（每5次额外+2）
        if (this.consecutiveKindActions % 5 == 0) {
            this.traumaResidue = Math.min(TRAUMA_NONE, this.traumaResidue + 2);
        }

        recordInteraction();
    }

    /**
     * 记录一次恶劣行为
     */
    public void recordCruelAction() {
        this.cruelCount = (this.cruelCount != null ? this.cruelCount : 0) + 1;
        this.consecutiveKindActions = 0;
        this.lastCruelActionAt = LocalDateTime.now();
        this.recoveryProgress = 0;
        this.updateImpression(-3);

        // 恶劣行为导致创伤倒退
        this.traumaResidue = Math.max(TRAUMA_ABSOLUTE, this.traumaResidue - 10);

        checkStockholmSyndrome();
        recordInteraction();
    }

    /**
     * 检查是否触发斯德哥尔摩综合征
     */
    private void checkStockholmSyndrome() {
        if (this.cruelCount >= 2 && this.kindCount >= 2 && this.impression < 30) {
            this.wasForced = true;
            if (RELATION_FRIEND.equalsIgnoreCase(this.relationType)) {
                this.relationType = RELATION_LOVER;
                this.loverStatus = LOVER_FORCED;
                // 记录严重创伤
                recordTrauma(30);
            }
        }
    }

    // ==================== 生命周期 ====================

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (intimacy == null) intimacy = 0;
        if (trust == null) trust = 0;
        if (interactionCount == null) interactionCount = 0;
        if (totalMessages == null) totalMessages = 0;
        if (totalChatMinutes == null) totalChatMinutes = 0;
        if (metAt == null) metAt = LocalDateTime.now();
        if (lastInteractionAt == null) lastInteractionAt = LocalDateTime.now();
        if (relationType == null) relationType = RELATION_FRIEND;
        if (loverStatus == null) loverStatus = LOVER_NORMAL;
        if (impression == null) impression = 0;
        if (impressionLevel == null) impressionLevel = "相识";
        if (wasForced == null) wasForced = false;
        if (cruelCount == null) cruelCount = 0;
        if (kindCount == null) kindCount = 0;
        if (flirtCount == null) flirtCount = 0;
        if (traumaResidue == null) traumaResidue = 100;
        if (consecutiveKindActions == null) consecutiveKindActions = 0;
        if (recoveryProgress == null) recoveryProgress = 0;
        if (proposalRejected == null) proposalRejected = false;
        if (rejectedCount == null) rejectedCount = 0;
        if (inHealingPeriod == null) inHealingPeriod = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ==================== 辅助方法 ====================

    /**
     * 是否为恋人关系
     */
    public boolean isLover() {
        return RELATION_LOVER.equalsIgnoreCase(relationType);
    }

    /**
     * 是否为健康恋爱
     */
    public boolean isHealthyRelationship() {
        return LOVER_NORMAL.equalsIgnoreCase(loverStatus);
    }

    /**
     * 是否为强迫恋爱
     */
    public boolean isForcedRelationship() {
        return RELATION_LOVER.equalsIgnoreCase(relationType)
               && (LOVER_FORCED.equalsIgnoreCase(loverStatus)
                   || LOVER_FEARFUL.equalsIgnoreCase(loverStatus));
    }

    // ==================== 告白被拒绝系统 ====================

    /** 被拒绝次数常量 */
    public static final int REJECTION_IMPRESSION_LOSS_BASE = 15;  // 基础印象损失
    public static final int REJECTION_COOLDOWN_HOURS = 72;        // 被拒绝后冷却72小时

    /**
     * 记录告白被拒绝
     * 正常人类被拒绝后的反应：印象下降、进入疗伤期、冷却延长
     */
    public void recordProposalRejected() {
        this.proposalRejected = true;
        this.rejectedCount = (this.rejectedCount != null ? this.rejectedCount : 0) + 1;
        this.rejectedAt = LocalDateTime.now();
        this.inHealingPeriod = true;

        // 印象值下降：基础-15，每多拒绝一次额外-5（最多-30）
        int impressionLoss = REJECTION_IMPRESSION_LOSS_BASE + Math.min(15, (this.rejectedCount - 1) * 5);
        this.impression = Math.max(-100, (this.impression != null ? this.impression : 0) - impressionLoss);
        this.impressionLevel = calculateImpressionLevel(this.impression);

        // 关系退回：如果是恋人降级为朋友，其他退回"深爱预备"或"挚友"
        if (RELATION_LOVER.equalsIgnoreCase(this.relationType)) {
            this.relationType = RELATION_FRIEND;
            this.loverStatus = LOVER_NORMAL;
            this.relationName = "被拒绝的前任";
        } else {
            // 退回关系等级
            if (this.impression >= 60) {
                this.relationName = "深爱预备";
            } else if (this.impression >= 30) {
                this.relationName = "挚友";
            } else {
                this.relationName = "好友";
            }
        }

        // 减少信任
        this.trust = Math.max(0, (this.trust != null ? this.trust : 50) - 10);
    }

    /**
     * 是否在疗伤期（被拒绝后需要时间恢复）
     */
    public boolean isInHealingPeriod() {
        if (this.inHealingPeriod == null || !this.inHealingPeriod) {
            return false;
        }
        // 疗伤期72小时
        if (this.rejectedAt != null) {
            return this.rejectedAt.plusHours(REJECTION_COOLDOWN_HOURS).isAfter(LocalDateTime.now());
        }
        return false;
    }

    /**
     * 结束疗伤期
     */
    public void endHealingPeriod() {
        this.inHealingPeriod = false;
    }

    /**
     * 更新印象值
     */
    public void updateImpression(int delta) {
        this.impression = Math.max(-100, Math.min(100, this.impression + delta));
        this.impressionLevel = calculateImpressionLevel(this.impression);
    }

    /**
     * 计算印象等级
     */
    public static String calculateImpressionLevel(int impression) {
        if (impression >= 80) return "挚友";
        if (impression >= 50) return "好友";
        if (impression >= 20) return "熟识";
        if (impression >= -20) return "相识";
        if (impression >= -50) return "戒备";
        return "敌对";
    }

    /**
     * 记录一次互动
     */
    public void recordInteraction() {
        this.interactionCount = (this.interactionCount != null ? this.interactionCount : 0) + 1;
        this.lastInteractionAt = LocalDateTime.now();
    }

    /**
     * 获取印象值颜色
     */
    public String getImpressionColor() {
        if (impression >= 50) return "#67C23A"; // 绿色
        if (impression >= 20) return "#85CE61"; // 浅绿
        if (impression >= -20) return "#909399"; // 灰色
        if (impression >= -50) return "#E6A23C"; // 橙色
        return "#F56C6C"; // 红色
    }

    /**
     * 获取印象值描述
     */
    public String getImpressionDesc() {
        return impressionLevel + " (" + impression + "/100)";
    }

    // ==================== CoercionCalculator 需要的方法 ====================

    /** 上次告白被拒绝时间 */
    private LocalDateTime lastRejectedTime;

    /** 告白冷却到期时间 */
    private LocalDateTime proposalCooldownUntil;

    /** 是否可能离开 */
    private Boolean mayLeave = false;

    /**
     * 检查是否可以再次告白
     */
    public boolean canProposeAgain() {
        if (proposalCooldownUntil == null) return true;
        return LocalDateTime.now().isAfter(proposalCooldownUntil);
    }

    /**
     * 获取剩余冷却时间（小时）
     */
    public long getRemainingCooldownHours() {
        if (proposalCooldownUntil == null) return 0;
        if (LocalDateTime.now().isAfter(proposalCooldownUntil)) return 0;
        return java.time.Duration.between(LocalDateTime.now(), proposalCooldownUntil).toHours();
    }

    /**
     * 获取被拒绝次数
     */
    public int getRejectCount() {
        return rejectedCount != null ? rejectedCount : 0;
    }

    /**
     * 设置被拒绝次数
     */
    public void setRejectCount(int count) {
        this.rejectedCount = count;
    }

    /**
     * 设置是否为恋人
     */
    public void setIsLover(boolean isLover) {
        if (isLover) {
            this.relationType = RELATION_LOVER;
        }
    }

    /**
     * 设置最后被拒绝时间
     */
    public void setLastRejectedTime(LocalDateTime time) {
        this.lastRejectedTime = time;
    }

    /**
     * 设置告白冷却到期时间
     */
    public void setProposalCooldownUntil(LocalDateTime time) {
        this.proposalCooldownUntil = time;
    }

    /**
     * 设置是否可以离开
     */
    public void setMayLeave(boolean mayLeave) {
        this.mayLeave = mayLeave;
    }
}
