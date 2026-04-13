package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DND 物品实体
 * 包含标准DND5e物品数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_items")
public class DndItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String itemId;

    @Column(nullable = false, length = 100)
    private String name;

    /** 物品类型: WEAPON/ARMOR/POTION/SCROLL/TOOL/WAND/GEAR/CURRENCY/OTHER */
    @Column(nullable = false, length = 50)
    private String type;

    /** 子类型 */
    private String subtype;

    /** 稀有度: COMMON/UNCOMMON/RARE/VERY_RARE/LEGENDARY */
    @Column(length = 20)
    private String rarity;

    /** 重量（磅） */
    @Column(precision = 6, scale = 2)
    private BigDecimal weight;

    /** 价格（铜币） */
    private Integer value;

    /** 伤害骰 */
    private String damage;

    /** 伤害类型 */
    private String damageType;

    /** 护甲值 */
    private Integer armorClass;

    /** 护甲类型: LIGHT/MEDIUM/HEAVY/SHIELD */
    private String armorType;

    /** 射程 */
    private String rangeReach;

    /** 属性JSON */
    @Column(columnDefinition = "TEXT")
    private String properties;

    /** 描述 */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** 是否需要同调 */
    private Boolean requiresAttunement;

    /** 来源: PHB/DMG/XGE/CUSTOM */
    @Column(length = 30)
    private String source;

    /** 是否魔法物品 */
    private Boolean isMagical;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
