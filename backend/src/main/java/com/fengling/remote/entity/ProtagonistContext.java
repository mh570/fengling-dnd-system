package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 主角上下文实体
 * 存储每个冒险会话的主角信息，供AI在剧情中使用
 *
 * 设计说明：
 * 1. 每个冒险会话只有一份主角上下文
 * 2. 包含主角的核心信息，用于Prompt注入
 * 3. 关系网络记录主角与所有伙伴的关系
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "protagonist_context")
public class ProtagonistContext {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 冒险会话ID */
    @Column(nullable = false, length = 100)
    private String sessionId;

    /** 用户ID */
    @Column(nullable = false, length = 100)
    private String userId;

    /** 主角角色ID */
    @Column(nullable = false, length = 100)
    private String characterId;

    /** 主角名称 */
    @Column(nullable = false, length = 100)
    private String characterName;

    /** 种族 */
    private String race;

    /** 职业 */
    private String characterClass;

    /** 等级 */
    private Integer level;

    /** 外貌描述 */
    private String appearance;

    /** 性格标签（JSON数组） */
    private String personalityTags;

    /** 当前HP */
    private Integer currentHp;

    /** 最大HP */
    private Integer maxHp;

    /** 金币 */
    private Long gold;

    /** 重要物品（JSON数组） */
    private String notableItems;

    /** 状态效果（JSON数组） */
    private String conditions;

    // ==================== 高级属性（情感/亲密场景） ====================
    
    /** 天真度 0-7 */
    private Integer purity;
    
    /** 意志力 0-6 */
    private Integer willpower;
    
    /** 认知广度 0-7 */
    private Integer awareness;
    
    /** 解放度 0-6 */
    private Integer lewdness;
    
    /** 展示欲 0-6 */
    private Integer exhibitionism;
    
    /** 探索欲 0-6 */
    private Integer xenophilia;
    
    /** 口部感知度 */
    private java.math.BigDecimal mouthSensitivity;
    
    /** 胸部感知度 */
    private java.math.BigDecimal chestSensitivity;
    
    /** 后部感知度 */
    private java.math.BigDecimal analSensitivity;
    
    /** 核心感知度 */
    private java.math.BigDecimal genitalSensitivity;
    
    /** 体液储量A(ml) */
    private Integer semenCapacity;
    
    /** 体液储量B(ml) */
    private Integer milkCapacity;
    
    /** 分泌状态 */
    private Boolean isLactating;
    
    /** 前部湿润度 0-120 */
    private Integer vaginalWetness;
    
    /** 后部湿润度 0-120 */
    private Integer analWetness;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (level == null) level = 1;
        if (gold == null) gold = 0L;
        if (currentHp == null) currentHp = 0;
        if (maxHp == null) maxHp = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取HP百分比
     */
    public int getHpPercentage() {
        if (maxHp == null || maxHp == 0) return 0;
        return (int) ((currentHp * 100.0) / maxHp);
    }

    /**
     * 获取状态摘要
     */
    public String getConditionsSummary() {
        if (conditions == null || conditions.isBlank()) {
            return "无异常状态";
        }
        return conditions;
    }

    /**
     * 获取关系数量
     */
    public int getRelationCount() {
        // 实际关系数量需要从关联表获取，这里返回0表示需要额外查询
        return 0;
    }
}
