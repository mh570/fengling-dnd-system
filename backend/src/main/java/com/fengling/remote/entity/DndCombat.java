package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DND 战斗会话
 * 管理战斗流程、回合顺序、参与者
 */
@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "dnd_combats")
public class DndCombat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属会话ID */
    @Column(name = "session_id", nullable = false, unique = true)
    private String sessionId;

    /** 战斗名称 */
    @Column(name = "combat_name", length = 200)
    private String combatName;

    /** 战斗状态: INACTIVE, ACTIVE, PAUSED, ENDED */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "INACTIVE";

    /** 当前回合数 */
    @Column(name = "current_round")
    @Builder.Default
    private Integer currentRound = 0;

    /** 当前行动者索引（在initiativeOrder中的位置） */
    @Column(name = "current_turn_index")
    @Builder.Default
    private Integer currentTurnIndex = 0;

    /** 先攻顺序JSON（包含角色ID、名称、先攻值） */
    @Column(name = "initiative_order", columnDefinition = "TEXT")
    private String initiativeOrder;

    /** 战斗类型：普通战斗、遭遇战、boss战 */
    @Column(name = "combat_type", length = 50)
    @Builder.Default
    private String combatType = "NORMAL";

    /** 难度等级：简单、中等、困难、致命 */
    @Column(name = "difficulty", length = 20)
    private String difficulty;

    /** 战斗描述/场景 */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /** 特殊规则/战斗变体 */
    @Column(name = "variants", length = 500)
    private String variants;

    /** 开始时间 */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** 结束时间 */
    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    /** 死亡/重伤记录JSON */
    @Column(name = "downed_record", columnDefinition = "TEXT")
    private String downedRecord;

    /** 总投掷次数 */
    @Column(name = "total_rolls")
    @Builder.Default
    private Integer totalRolls = 0;

    /** 伤害总量 */
    @Column(name = "total_damage")
    @Builder.Default
    private Integer totalDamage = 0;

    /** 创建者 */
    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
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

    // ==================== 状态常量 ====================
    public static class Status {
        public static final String INACTIVE = "INACTIVE";   // 未开始
        public static final String ACTIVE = "ACTIVE";       // 进行中
        public static final String PAUSED = "PAUSED";       // 暂停
        public static final String ENDED = "ENDED";         // 已结束
    }

    // ==================== 先攻条目 ====================
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InitiativeEntry {
        private String characterId;
        private String characterName;
        private String characterType;  // PLAYER, NPC, DM
        private Integer initiative;    // 先攻值（不含掷骰）
        private Integer initiativeRoll; // 掷骰结果
        private Integer totalInitiative; // 总和
        private Boolean isActive;       // 当前回合是否行动
        private Boolean hasActed;       // 本回合是否已行动
        private Boolean isDefeated;     // 是否被击败
        private Integer currentHp;
        private Integer maxHp;
    }

    // ==================== 行动类型 ====================
    public static class ActionType {
        public static final String MOVE = "MOVE";                 // 移动
        public static final String ATTACK = "ATTACK";             // 攻击
        public static final String CAST_SPELL = "CAST_SPELL";     // 施法
        public static final String DODGE = "DODGE";               // 闪避
        public static final String HELP = "HELP";                 // 帮助
        public static final String HIDE = "HIDE";                 // 躲藏
        public static final String DASH = "DASH";                 // 冲刺
        public static final String DISENGAGE = "DISENGAGE";       // 脱离
        public static final String READY = "READY";               // 待机
        public static final String USE_OBJECT = "USE_OBJECT";     // 使用物品
        public static final String GRAPPLE = "GRAPPLE";           // 擒抱
        public static final String SHOVE = "SHOVE";               // 推撞
        public static final String CLIMB = "CLIMB";                // 攀爬
        public static final String SWIM = "SWIM";                  // 游泳
        public static final String OTHER = "OTHER";               // 其他

        public static String getName(String type) {
            return switch (type) {
                case MOVE -> "移动";
                case ATTACK -> "攻击";
                case CAST_SPELL -> "施法";
                case DODGE -> "闪避";
                case HELP -> "帮助";
                case HIDE -> "躲藏";
                case DASH -> "冲刺";
                case DISENGAGE -> "脱离";
                case READY -> "待机";
                case USE_OBJECT -> "使用物品";
                case GRAPPLE -> "擒抱";
                case SHOVE -> "推撞";
                case CLIMB -> "攀爬";
                case SWIM -> "游泳";
                default -> type;
            };
        }
    }
}
