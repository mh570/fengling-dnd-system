package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色物品关联实体（背包/装备）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_character_items")
public class DndCharacterItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String characterId;

    @Column(nullable = false)
    private String itemId;

    /** 数量 */
    private Integer quantity;

    /** 是否装备 */
    private Boolean equipped;

    /** 装备槽位: MAINHAND/OFFHAND/HEAD/CHEST/LEGS/FEET/ARMS/RING1/RING2/AMULET/BELT */
    private String equippedSlot;

    /** 是否魔法物品 */
    private Boolean isMagical;

    /** 自定义名称 */
    private String customName;

    /** 是否已同调 */
    private Boolean attuned;

    /** 当前充能 */
    private Integer charges;

    /** 最大充能 */
    private Integer maxCharges;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (quantity == null) quantity = 1;
        if (equipped == null) equipped = false;
        if (attuned == null) attuned = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
