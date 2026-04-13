package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色已获特性实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_character_features")
public class DndCharacterFeature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String characterId;

    @Column(nullable = false, length = 100)
    private String featureName;

    @Column(columnDefinition = "TEXT")
    private String featureDesc;

    /** 特性类型: CLASS_FEATURE/RACE_TRAIT/FEAT/ITEM_PROPERTY */
    private String featureType;

    /** 来源职业 */
    private String sourceClass;

    /** 来源等级 */
    private Integer sourceLevel;

    /** 来源种族 */
    private String sourceRace;

    /** 来源物品 */
    private String sourceItem;

    private LocalDateTime acquiredAt;
    private String sessionId;

    @PrePersist
    protected void onCreate() {
        acquiredAt = LocalDateTime.now();
    }
}
