package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND NPC关系表
 * 记录玩家与NPC之间的印象值、声望、互动等
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_npc_relations",
       uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "character_id", "username"}),
       indexes = {
           @Index(name = "idx_dnd_npc_session", columnList = "session_id"),
           @Index(name = "idx_dnd_npc_character", columnList = "character_id"),
           @Index(name = "idx_dnd_npc_username", columnList = "username")
       })
public class DndNpcRelation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属冒险会话ID */
    @Column(name = "session_id", nullable = false, length = 50)
    private String sessionId;

    /** NPC角色ID */
    @Column(name = "character_id", nullable = false, length = 50)
    private String characterId;

    /** NPC角色名称 */
    @Column(name = "character_name", length = 100)
    private String characterName;

    /** 玩家用户名 */
    @Column(nullable = false, length = 50)
    private String username;

    /** 印象值 (-100 ~ 100) */
    @Column(name = "impression")
    @Builder.Default
    private Integer impression = 0;

    /** 声望值 */
    @Column(name = "reputation")
    @Builder.Default
    private Integer reputation = 0;

    /** 关系类型: FRIENDLY/NEUTRAL/HOSTILE/LOVER */
    @Column(name = "relation_type", length = 20)
    @Builder.Default
    private String relationType = "FRIENDLY";

    /** 恋人状态: NORMAL/FORCED/ANXIOUS/FEARFUL (仅LOVER关系有效) */
    @Column(name = "lover_status", length = 20)
    @Builder.Default
    private String loverStatus = "NORMAL";

    /** 是否灵魂伴侣 */
    @Column(name = "is_soulmate")
    @Builder.Default
    private Boolean isSoulmate = false;

    /** 善举次数 */
    @Column(name = "kind_count")
    @Builder.Default
    private Integer kindCount = 0;

    /** 残忍次数 */
    @Column(name = "cruel_count")
    @Builder.Default
    private Integer cruelCount = 0;

    /** 是否曾强迫过（用于判断斯德哥尔摩） */
    @Column(name = "was_forced")
    @Builder.Default
    private Boolean wasForced = false;

    /** 最后强迫行为时间 */
    @Column(name = "last_cruel_action_at")
    private LocalDateTime lastCruelActionAt;

    /** 调情次数 */
    @Column(name = "flirt_count")
    @Builder.Default
    private Integer flirtCount = 0;

    /** 互动次数 */
    @Column(name = "interaction_count")
    @Builder.Default
    private Integer interactionCount = 0;

    /** 已完成委托数 */
    @Column(name = "quests_completed")
    @Builder.Default
    private Integer questsCompleted = 0;

    /** 最后互动时间 */
    @Column(name = "last_interaction_at")
    private LocalDateTime lastInteractionAt;

    /** 备注 */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /** 记忆（JSON格式） */
    @Column(columnDefinition = "TEXT")
    private String memory;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * 获取印象等级描述
     */
    public String getImpressionLevel() {
        if (impression >= 80) return "挚友";
        if (impression >= 50) return "好友";
        if (impression >= 20) return "熟识";
        if (impression >= 0) return "相识";
        if (impression >= -20) return "陌生";
        if (impression >= -50) return "戒备";
        return "敌对";
    }

    /**
     * 获取声望等级描述
     */
    public String getReputationLevel() {
        if (reputation >= 100) return "传奇";
        if (reputation >= 50) return "著名";
        if (reputation >= 20) return "知名";
        if (reputation >= 0) return "普通";
        return "恶名";
    }
}
